package com.dgtcp.gbufet_backend.prestataire.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.audit.service.RefusAuditRecorder;
import com.dgtcp.gbufet_backend.liquidation.repository.LiquidationRepository;
import com.dgtcp.gbufet_backend.prestataire.dto.PrestaireDTO;
import com.dgtcp.gbufet_backend.prestataire.mapper.PrestaireMapper;
import com.dgtcp.gbufet_backend.prestataire.model.Prestataire;
import com.dgtcp.gbufet_backend.prestataire.model.TypePrestataire;
import com.dgtcp.gbufet_backend.prestataire.repository.PrestaireRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional
public class PrestaireService {

    /** Statut d'un dossier de liquidation encore brouillon ; tout autre statut = dossier soumis. */
    private static final String STATUT_BROUILLON = "C1";

    private final PrestaireRepository repository;
    private final PrestaireMapper mapper;
    private final AuditService auditService;
    private final LiquidationRepository liquidationRepository;
    private final RowLocker rowLocker;
    private final RefusAuditRecorder refusAuditRecorder;

    @Transactional(readOnly = true)
    public Page<PrestaireDTO> getAll(Pageable pageable) {
        return repository.findAllByDeletedFalse(pageable).map(this::versDto);
    }

    /** Prestataires proposables sur un nouveau dossier : actifs et non supprimés, triés par nom. */
    @Transactional(readOnly = true)
    public List<PrestaireDTO> getActifs() {
        return repository.findActifs().stream().map(mapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public PrestaireDTO getByPublicId(String publicId) {
        return repository.findByPublicIdAndDeletedFalse(publicId)
                .map(this::versDto)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
    }

    public PrestaireDTO create(PrestaireDTO dto) {
        normalise(dto);
        validerSelonType(dto);
        verifierIdentifiantFiscalLibre(dto.getIdentifiantFiscal(), null);
        Prestataire entity = mapper.toEntity(dto);
        Prestataire saved = repository.save(entity);
        auditService.logAction("CREATE", "PRESTATAIRE", saved.getPublicId(),
                "Création prestataire: " + saved.getDisplayName(), AuditLog.ActionStatus.SUCCESS);
        return versDto(saved);
    }

    /**
     * Suppression logique, refusée dès que le prestataire porte un dossier : soumis (hors C1) ou brouillon
     * (le brouillon perdrait son prestataire). Il se désactive alors.
     */
    public void delete(String publicId) {
        Prestataire prestataire = repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        // Verrou avant les contrôles : une suppression ou un dossier simultané attend, puis relit l'état à jour.
        rowLocker.lock(prestataire);
        if (Boolean.TRUE.equals(prestataire.getDeleted())) {
            throw refus("DELETE", publicId, ErrorMessages.PRESTATAIRE_DEJA_SUPPRIME);
        }
        if (porteDossierSoumis(prestataire)) {
            throw refus("DELETE", publicId, ErrorMessages.PRESTATAIRE_SUPPRESSION_DOSSIER_SOUMIS);
        }
        if (liquidationRepository.existsByPrestataire(prestataire)) {
            throw refus("DELETE", publicId, ErrorMessages.PRESTATAIRE_SUPPRESSION_BROUILLON);
        }
        prestataire.setDeleted(true);
        prestataire.setDeletedAt(LocalDateTime.now());
        prestataire.setDeletedBy(SecurityContextHolder.getContext().getAuthentication().getName());
        prestataire.setActive(false);
        repository.save(prestataire);
        auditService.logAction("DELETE", "PRESTATAIRE", publicId,
                "Suppression prestataire: " + prestataire.getDisplayName(), AuditLog.ActionStatus.SUCCESS);
    }

    public PrestaireDTO updatePrestataire(String publicId, PrestaireDTO dto) {
        normalise(dto);
        validerSelonType(dto);
        Prestataire prestataire = repository.findByPublicIdAndDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        // Verrou avant toute lecture : une suppression ou un dossier simultané attend, puis relit l'état à jour.
        rowLocker.lock(prestataire);
        if (Boolean.TRUE.equals(prestataire.getDeleted())) {
            throw new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND);
        }
        if (identiteModifiee(prestataire, dto) && porteDossierSoumis(prestataire)) {
            throw refus("UPDATE", publicId, ErrorMessages.PRESTATAIRE_IDENTITE_VERROUILLEE);
        }
        verifierIdentifiantFiscalLibre(dto.getIdentifiantFiscal(), prestataire);

        String avant = decrire(prestataire);
        prestataire.setTypePrestataire(dto.getTypePrestataire());
        prestataire.setDenominationSociale(dto.getDenominationSociale());
        prestataire.setFormeJuridique(dto.getFormeJuridique());
        prestataire.setIdentifiantFiscal(dto.getIdentifiantFiscal());
        prestataire.setNom(dto.getNom());
        prestataire.setPrenom(dto.getPrenom());
        prestataire.setNumeroPiece(dto.getNumeroPiece());
        prestataire.setSpecialite(dto.getSpecialite());
        prestataire.setAdresse(dto.getAdresse());
        prestataire.setTelephone(dto.getTelephone());
        prestataire.setEmail(dto.getEmail());
        prestataire.setActive(dto.getActive());

        Prestataire saved = repository.save(prestataire);
        auditService.logAction("UPDATE", "PRESTATAIRE", saved.getPublicId(),
                "Mise à jour prestataire: " + saved.getDisplayName() + " — avant : " + avant
                        + " ; après : " + decrire(saved),
                AuditLog.ActionStatus.SUCCESS);
        return versDto(saved);
    }

    /** Inscrit le refus en FAILED (transaction séparée, survit à l'annulation) puis renvoie l'exception à lever. */
    private BusinessException refus(String action, String publicId, String message) {
        refusAuditRecorder.operationRefusee(action, "PRESTATAIRE", publicId, message);
        return new BusinessException(message);
    }

    private PrestaireDTO versDto(Prestataire p) {
        PrestaireDTO dto = mapper.toDto(p);
        dto.setIdentiteVerrouillee(porteDossierSoumis(p));
        return dto;
    }

    /** Dossier soumis = toute liquidation hors C1 (brouillon). */
    private boolean porteDossierSoumis(Prestataire p) {
        return liquidationRepository.existsByPrestataireAndStatutCodeNot(p, STATUT_BROUILLON);
    }

    private boolean identiteModifiee(Prestataire p, PrestaireDTO dto) {
        return p.getTypePrestataire() != dto.getTypePrestataire()
                || !Objects.equals(p.getDenominationSociale(), dto.getDenominationSociale())
                || !Objects.equals(p.getNom(), dto.getNom())
                || !Objects.equals(p.getPrenom(), dto.getPrenom())
                || !Objects.equals(p.getIdentifiantFiscal(), dto.getIdentifiantFiscal())
                || !Objects.equals(p.getNumeroPiece(), dto.getNumeroPiece());
    }

    /** Doublon d'identifiant fiscal (supprimés compris : la colonne est unique en base). */
    private void verifierIdentifiantFiscalLibre(String identifiantFiscal, Prestataire courant) {
        if (identifiantFiscal == null) return;
        repository.findByIdentifiantFiscal(identifiantFiscal)
                .filter(autre -> courant == null || !autre.getPublicId().equals(courant.getPublicId()))
                .ifPresent(autre -> {
                    throw new BusinessException(Boolean.TRUE.equals(autre.getDeleted())
                            ? ErrorMessages.PRESTATAIRE_IFU_SUPPRIME
                            : ErrorMessages.PRESTATAIRE_IFU_EXISTANT);
                });
    }

    private String decrire(Prestataire p) {
        return "type=" + p.getTypePrestataire() + ", dénomination=" + p.getDenominationSociale()
                + ", forme juridique=" + p.getFormeJuridique() + ", identifiant fiscal=" + p.getIdentifiantFiscal()
                + ", nom=" + p.getNom() + ", prénom=" + p.getPrenom() + ", pièce=" + p.getNumeroPiece()
                + ", spécialité=" + p.getSpecialite() + ", adresse=" + p.getAdresse()
                + ", téléphone=" + p.getTelephone() + ", email=" + p.getEmail() + ", actif=" + p.getActive();
    }

    // ── Champs obligatoires selon le type (miroir du formulaire) ──────────────
    private void validerSelonType(PrestaireDTO dto) {
        if (dto.getTypePrestataire() == TypePrestataire.INDIVIDUEL) {
            if (tropCourt(dto.getNom()) || tropCourt(dto.getPrenom())) {
                throw new BusinessException(ErrorMessages.NOM_PRENOM_REQUIRED);
            }
        } else if (tropCourt(dto.getDenominationSociale())) {
            throw new BusinessException(ErrorMessages.DENOMINATION_REQUIRED);
        }
    }

    private boolean tropCourt(String s) {
        return s == null || s.trim().length() < 3;
    }

    // ── Normalisation avant enregistrement ────────────────────────────────────
    private void normalise(PrestaireDTO dto) {
        // Le formulaire envoie "" pour les champs non renseignés : ils sont enregistrés à null
        // (sinon l'unicité de l'identifiant fiscal verrait deux chaînes vides).
        dto.setDenominationSociale(videEnNull(dto.getDenominationSociale()));
        dto.setFormeJuridique(videEnNull(dto.getFormeJuridique()));
        dto.setIdentifiantFiscal(videEnNull(dto.getIdentifiantFiscal()));
        dto.setNom(videEnNull(dto.getNom()));
        dto.setPrenom(videEnNull(dto.getPrenom()));
        dto.setNumeroPiece(videEnNull(dto.getNumeroPiece()));
        dto.setSpecialite(videEnNull(dto.getSpecialite()));
        dto.setAdresse(videEnNull(dto.getAdresse()));
        dto.setTelephone(videEnNull(dto.getTelephone()));
        dto.setEmail(videEnNull(dto.getEmail()));
        if (dto.getActive() == null) {
            dto.setActive(true);
        }
        if (dto.getDenominationSociale() != null) {
            dto.setDenominationSociale(dto.getDenominationSociale().toUpperCase());
        }
        if (dto.getNom() != null) {
            dto.setNom(dto.getNom().toUpperCase());
        }
        if (dto.getPrenom() != null) {
            dto.setPrenom(capitalize(dto.getPrenom()));
        }
    }

    private String videEnNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    /** Met la première lettre de chaque mot en majuscule, le reste en minuscule. */
    private String capitalize(String s) {
        if (s == null || s.isBlank()) return s;
        String[] words = s.toLowerCase().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return sb.toString();
    }
}
