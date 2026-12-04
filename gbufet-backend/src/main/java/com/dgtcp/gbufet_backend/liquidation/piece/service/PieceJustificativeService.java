package com.dgtcp.gbufet_backend.liquidation.piece.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.liquidation.model.Liquidation;
import com.dgtcp.gbufet_backend.liquidation.piece.dto.PieceJustificativeDTO;
import com.dgtcp.gbufet_backend.liquidation.piece.model.PieceJustificative;
import com.dgtcp.gbufet_backend.liquidation.piece.model.TypePiece;
import com.dgtcp.gbufet_backend.liquidation.piece.repository.PieceJustificativeRepository;
import com.dgtcp.gbufet_backend.liquidation.repository.LiquidationRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.ApresTransaction;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.security.DirectionScope;
import com.dgtcp.gbufet_backend.shared.stockage.StockageException;
import com.dgtcp.gbufet_backend.shared.stockage.StockageFichiers;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import com.dgtcp.gbufet_backend.shared.util.Limites;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;

/**
 * Pièces justificatives d'une liquidation : liste, ajout, téléchargement, retrait.
 *
 * <p>Règles : un fichier au plus par pièce (bon de commande, bon de livraison, facture, autre pièce) ;
 * en envoyer un pour une pièce qui en a déjà un le remplace. On consulte les pièces de toute
 * liquidation qu'on peut voir (même périmètre de direction) ; on n'en ajoute, remplace ou retire que
 * tant que la liquidation est en brouillon (C1). La liquidation est
 * verrouillée pendant un ajout ou un retrait : une soumission simultanée attend, puis voit les pièces
 * à jour.
 *
 * <p>Le contenu passe par le port {@link StockageFichiers} ; la base et le stockage restent d'accord
 * grâce à {@link ApresTransaction}.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PieceJustificativeService {

    private static final String STATUT_BROUILLON = "C1";
    private static final String ENTITE_AUDIT = "LIQUIDATION";
    /** Ordre métier des pièces (celui de l'énumération, pas l'ordre alphabétique des codes), puis d'ajout. */
    private static final Comparator<PieceJustificative> ORDRE_AFFICHAGE = Comparator
            .comparing(PieceJustificative::getTypePiece)
            .thenComparing(PieceJustificative::getCreatedAt);

    private final PieceJustificativeRepository repository;
    private final LiquidationRepository liquidationRepository;
    private final StockageFichiers stockage;
    private final ControleFichier controle;
    private final DirectionScope directionScope;
    private final RowLocker rowLocker;
    private final AuditService auditService;

    /** Fichier prêt à être envoyé au navigateur. Le flux est fermé par l'appelant. */
    public record FichierTelecharge(String nom, String typeMime, long taille, InputStream contenu) {
    }

    @Transactional(readOnly = true)
    public List<PieceJustificativeDTO> lister(String liquidationId) {
        Liquidation liquidation = liquidationAccessible(liquidationId);
        return repository.findAllByLiquidation(liquidation).stream()
                .sorted(ORDRE_AFFICHAGE)
                .map(PieceJustificativeDTO::de)
                .toList();
    }

    public PieceJustificativeDTO ajouter(String liquidationId, TypePiece type, MultipartFile fichier) {
        if (type == null) {
            throw new BusinessException(ErrorMessages.PIECE_TYPE_OBLIGATOIRE);
        }
        Liquidation liquidation = brouillonVerrouille(liquidationId);
        if (!type.aUnNumero(liquidation)) {
            throw new BusinessException(String.format(ErrorMessages.PIECE_NUMERO_AVANT_FICHIER, type.getLibelle()));
        }
        ControleFichier.FichierAccepte accepte = controle.controler(fichier);

        MessageDigest sha256 = sha256();
        String cle;
        try (InputStream contenu = new DigestInputStream(fichier.getInputStream(), sha256)) {
            cle = stockage.enregistrer(contenu);
        } catch (IOException e) {
            throw new StockageException("Lecture du fichier reçu impossible", e);
        }
        // Base annulée (refus, panne) : le fichier ne doit pas rester orphelin sur le stockage
        ApresTransaction.siAnnulee(() -> stockage.supprimer(cle));

        // Un fichier par pièce : l'ancien est remplacé (contrainte d'unicité, d'où le flush avant l'insertion)
        String remplace = repository.findByLiquidationAndTypePiece(liquidation, type)
                .map(ancienne -> {
                    repository.delete(ancienne);
                    repository.flush();
                    String ancienneCle = ancienne.getCleStockage();
                    ApresTransaction.siValidee(() -> stockage.supprimer(ancienneCle));
                    return ancienne.getNomFichier();
                })
                .orElse(null);

        PieceJustificative piece = repository.save(PieceJustificative.builder()
                .liquidation(liquidation)
                .typePiece(type)
                .nomFichier(accepte.nom())
                .format(accepte.format())
                .taille(fichier.getSize())
                .empreinteSha256(HexFormat.of().formatHex(sha256.digest()))
                .cleStockage(cle)
                .build());

        String details = remplace == null
                ? description("Pièce ajoutée", piece)
                : description("Pièce remplacée", piece) + " | Remplace « " + Limites.tronquer(remplace, 80) + " »";
        auditService.logAction("PIECE_AJOUT", ENTITE_AUDIT, liquidation.getPublicId(), details, AuditLog.ActionStatus.SUCCESS);
        return PieceJustificativeDTO.de(piece);
    }

    @Transactional(readOnly = true)
    public FichierTelecharge telecharger(String liquidationId, String pieceId) {
        PieceJustificative piece = piece(liquidationAccessible(liquidationId), pieceId);
        return new FichierTelecharge(piece.getNomFichier(), piece.getFormat().getTypeMime(),
                piece.getTaille(), stockage.ouvrir(piece.getCleStockage()));
    }

    public void retirer(String liquidationId, String pieceId) {
        Liquidation liquidation = brouillonVerrouille(liquidationId);
        PieceJustificative piece = piece(liquidation, pieceId);
        repository.delete(piece);
        String cle = piece.getCleStockage();
        ApresTransaction.siValidee(() -> stockage.supprimer(cle));
        auditService.logAction("PIECE_RETRAIT", ENTITE_AUDIT, liquidation.getPublicId(),
                description("Pièce retirée", piece), AuditLog.ActionStatus.SUCCESS);
    }

    /**
     * Une pièce qui a un fichier garde son numéro : contrôle appelé par la modification de la liquidation,
     * sur ses nouvelles valeurs, avant enregistrement (dans la transaction de cette modification).
     */
    public void verifierNumeros(Liquidation liquidation) {
        repository.findAllByLiquidation(liquidation).stream()
                .map(PieceJustificative::getTypePiece)
                .filter(type -> !type.aUnNumero(liquidation))
                .findFirst()
                .ifPresent(type -> {
                    throw new BusinessException(String.format(ErrorMessages.PIECE_NUMERO_FICHIER_JOINT, type.getLibelle()));
                });
    }

    /**
     * Retire toutes les pièces d'une liquidation supprimée. Appelée par la suppression de la liquidation,
     * qui a déjà verrouillé le dossier et contrôlé son statut et son périmètre.
     */
    public void retirerToutes(Liquidation liquidation) {
        List<PieceJustificative> pieces = repository.findAllByLiquidation(liquidation);
        if (pieces.isEmpty()) return;
        repository.deleteAll(pieces);
        List<String> cles = pieces.stream().map(PieceJustificative::getCleStockage).toList();
        ApresTransaction.siValidee(() -> cles.forEach(stockage::supprimer));
    }

    // ── Contrôles ────────────────────────────────────────────────────────────

    private Liquidation liquidationAccessible(String liquidationId) {
        Liquidation liquidation = liquidationRepository.findByPublicId(liquidationId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        directionScope.assertCanAccess(liquidation.getLigneBudgetaire().getDirection());
        return liquidation;
    }

    /** Verrouillée avant la relecture du statut : une soumission simultanée ne passe pas entre les deux. */
    private Liquidation brouillonVerrouille(String liquidationId) {
        Liquidation liquidation = rowLocker.lock(liquidationAccessible(liquidationId));
        if (!STATUT_BROUILLON.equals(liquidation.getStatut().getCode())) {
            throw new BusinessException(ErrorMessages.PIECES_LIQUIDATION_NON_BROUILLON);
        }
        return liquidation;
    }

    private PieceJustificative piece(Liquidation liquidation, String pieceId) {
        return repository.findByPublicIdAndLiquidation(pieceId, liquidation)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
    }

    private static String description(String action, PieceJustificative piece) {
        return action + " : " + piece.getTypePiece().getLibelle() + " « " + Limites.tronquer(piece.getNomFichier(), 80)
                + " » (" + Math.max(1, piece.getTaille() / 1024) + " Ko) | Réf. "
                + Limites.tronquer(piece.getLiquidation().getReference(), 50);
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
