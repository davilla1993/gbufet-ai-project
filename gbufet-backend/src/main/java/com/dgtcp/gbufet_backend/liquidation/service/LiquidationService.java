package com.dgtcp.gbufet_backend.liquidation.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.liquidation.piece.service.PieceJustificativeService;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.service.ExerciceControle;
import com.dgtcp.gbufet_backend.liquidation.dto.LiquidationDTO;
import com.dgtcp.gbufet_backend.liquidation.mapper.LiquidationMapper;
import com.dgtcp.gbufet_backend.liquidation.model.Liquidation;
import com.dgtcp.gbufet_backend.liquidation.model.LiquidationStatut;
import com.dgtcp.gbufet_backend.liquidation.model.TypeLiquidation;
import com.dgtcp.gbufet_backend.liquidation.repository.LiquidationRepository;
import com.dgtcp.gbufet_backend.liquidation.repository.LiquidationStatutRepository;
import com.dgtcp.gbufet_backend.prestataire.model.Prestataire;
import com.dgtcp.gbufet_backend.prestataire.repository.PrestaireRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.security.DirectionScope;
import com.dgtcp.gbufet_backend.shared.util.CalculMontants;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import com.dgtcp.gbufet_backend.shared.util.Limites;
import com.dgtcp.gbufet_backend.shared.util.Montants;
import com.dgtcp.gbufet_backend.shared.util.TraitementParLot;
import com.dgtcp.gbufet_backend.compte.service.CompteReserveService;
import com.dgtcp.gbufet_backend.shared.workflow.PropreDossierAuditor;
import com.dgtcp.gbufet_backend.shared.workflow.TransitionAuditor;
import com.dgtcp.gbufet_backend.shared.workflow.WorkflowTransitions;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import com.dgtcp.gbufet_backend.shared.util.LikeEscaper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class LiquidationService {

    private final LiquidationRepository repository;
    private final LigneBudgetaireRepository ligneRepository;
    private final PrestaireRepository prestaireRepository;
    private final LiquidationStatutRepository statutRepository;
    private final com.dgtcp.gbufet_backend.budget.repository.TrimestreRepository trimestreRepository;
    private final LiquidationMapper mapper;
    private final AuditService auditService;
    private final CompteReserveService compteReserveService;
    private final DirectionScope directionScope;
    private final TransitionAuditor transitionAuditor;
    private final PropreDossierAuditor propreDossierAuditor;
    private final RowLocker rowLocker;
    private final LiquidationReferenceGenerator referenceGenerator;
    private final ExerciceControle exerciceControle;
    private final PieceJustificativeService pieceJustificativeService;

    /** En attente d'autorisation de dépassement du solde du compte de réserve (TGE). */
    public static final String STATUT_ATTENTE_TGE = "C4T";
    /** Rejet définitif par le TGE (dépassement refusé) : rien n'est imputé, la liquidation sera refaite. */
    public static final String STATUT_REFUS_TGE = "C4R";
    public static final String PERMISSION_DEPASSEMENT = "compte:overdraft";

    /** Rejets : permis sur un exercice clos, pour qu'un dossier en cours puisse être clos avec son motif. */
    private static final Set<String> STATUTS_REJET = Set.of("C3B", "C4B", STATUT_REFUS_TGE);

    /** Validation / approbation (C3A, C4A, y compris la décision TGE) : interdites sur son propre dossier. */
    private static final Set<String> TRIS_AUTORISES = Set.of("dateLiquidation", "reference", "montant", "trimestre");
    private static final Set<String> STATUTS_VALIDATION = Set.of("C3A", "C4A");
    /**
     * Ordre d'affichage des statuts dans les listes : le circuit dans l'ordre (ce qui attend
     * une décision avant ce qui est réglé), puis les rejets. C4T (en attente du TGE) passe donc
     * avant C4A, contrairement à l'ordre alphabétique des codes.
     */
    private static final List<String> ORDRE_STATUTS =
            List.of("C1", "C2", "C3A", "C4T", "C4A", "C3B", "C4B", "C4R");

    // Circuit C3 — chaque transition exige TOUTES les permissions listées.
    // Une approbation (→ C4A) qui dépasse le solde du compte de réserve est aiguillée vers C4T :
    // le TGE l'autorise (C4T → C4A, le solde devient négatif) ou la rejette (C4T → C4R, motif obligatoire).
    private static final WorkflowTransitions TRANSITIONS = WorkflowTransitions.builder()
            .allow("C1",  "C2",  "liquidation:submit")
            .allow("C2",  "C3A", "liquidation:validate")
            .allow("C2",  "C3B", "liquidation:validate")
            .allow("C3A", "C4A", "liquidation:approve")
            .allow("C3A", "C4B", "liquidation:approve")
            .allow(STATUT_ATTENTE_TGE, "C4A", PERMISSION_DEPASSEMENT)
            .allow(STATUT_ATTENTE_TGE, STATUT_REFUS_TGE, PERMISSION_DEPASSEMENT)
            .motifRequiredFor("C3B", "C4B", STATUT_REFUS_TGE)
            .build();

    // ── Création — statut initial C1 (Brouillon) ────────────────────────────
    public LiquidationDTO create(LiquidationDTO dto) {
        LigneBudgetaire ligne = ligneRepository.findByPublicId(dto.getLignePublicId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        directionScope.assertCanAccess(ligne.getDirection());

        if (!"D4A".equals(ligne.getStatut().getCode())) {
            throw new BusinessException(ErrorMessages.LIGNE_NOT_ADOPTED);
        }

        TypeLiquidation type = dto.getTypeLiquidation();
        if (type == null) {
            throw new BusinessException(ErrorMessages.LIQUIDATION_TYPE_REQUIRED);
        }

        Prestataire prestataire = validerSaisie(dto, type, ligne, null);

        // NOTE : l'imputation sur exécution N'a PAS lieu ici.
        // Elle se fait lors de la validation finale par l'OP (→ C4A).
        LiquidationStatut statut = statutRepository.findByCode("C1")
                .orElseThrow(() -> new BusinessException(ErrorMessages.STATUT_C1_NOT_FOUND));

        // Génération de la référence (LQ-ANNÉE-SEQ)
        String reference = referenceGenerator.next(ligne.getExercice());

        Liquidation liquidation = Liquidation.builder()
                .reference(reference)
                .ligneBudgetaire(ligne)
                .typeLiquidation(type)
                .prestataire(prestataire)
                .beneficiaire(prestataire == null ? dto.getBeneficiaire() : null)
                .objet(prestataire != null ? dto.getObjet().trim() : null)
                .montant(dto.getMontant())
                .numeroBonCommande(dto.getNumeroBonCommande())
                .numeroBonLivraison(dto.getNumeroBonLivraison())
                .numeroFacture(dto.getNumeroFacture())
                .autrePiece(dto.getAutrePiece())
                .trimestre(dto.getTrimestre())
                .dateLiquidation(dto.getDateLiquidation())
                .observation(dto.getObservation())
                .statut(statut)
                .build();

        Liquidation saved = repository.save(liquidation);
        auditService.logAction("CREATE", "LIQUIDATION", saved.getPublicId(),
                "Liquidation T" + dto.getTrimestre() + " de " + dto.getMontant() +
                " FCFA sur " + ligne.getNomenclature().getCode() +
                " — " + (prestataire != null ? prestataire.getDisplayName() : dto.getBeneficiaire()),
                AuditLog.ActionStatus.SUCCESS);

        return mapper.toDto(saved);
    }

    /**
     * Contrôles de saisie communs à la création et à la modification (miroir du formulaire) :
     * prestataire ou bénéficiaire selon le type, montant > 0, trimestre 1–4 (observation facultative, sans longueur minimale)
     * ouvert, date obligatoire, montant ≤ disponible de la ligne.
     * L'exercice doit être ouvert. Un prestataire inactif est refusé, sauf s'il s'agit du prestataire
     * déjà porté par le brouillon (prestataireActuel, null à la création).
     * Retourne le prestataire résolu (ou null).
     */
    private Prestataire validerSaisie(LiquidationDTO dto, TypeLiquidation type, LigneBudgetaire ligne,
                                      Prestataire prestataireActuel) {
        // Verrou exercice puis trimestre (même ordre que l'ouverture et la clôture) : une clôture de trimestre
        // simultanée attend la fin de cette saisie, ou la saisie voit le trimestre clôturé après le verrou.
        exerciceControle.assertOuvert(rowLocker.lock(ligne.getExercice()));

        Prestataire prestataire = null;
        if (type == TypeLiquidation.PRESTATION_EXTERNE) {
            if (dto.getPrestairePublicId() == null || dto.getPrestairePublicId().isBlank()) {
                throw new BusinessException(ErrorMessages.PRESTATAIRE_REQUIRED);
            }
            prestataire = prestaireRepository.findByPublicIdAndDeletedFalse(dto.getPrestairePublicId())
                    .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.PRESTATAIRE_NOT_FOUND));
            assertPrestataireSaisissable(prestataire, prestataireActuel);
            if (dto.getObjet() == null || dto.getObjet().isBlank()) {
                throw new BusinessException(ErrorMessages.OBJET_REQUIRED);
            }
            if (dto.getObjet().trim().length() < 3) {
                throw new BusinessException(ErrorMessages.OBJET_MIN_3);
            }
        } else {
            if (dto.getBeneficiaire() == null || dto.getBeneficiaire().isBlank()) {
                throw new BusinessException(ErrorMessages.BENEFICIAIRE_REQUIRED);
            }
            if (dto.getBeneficiaire().trim().length() < 3) {
                throw new BusinessException(ErrorMessages.BENEFICIAIRE_MIN_3);
            }
        }

        if (dto.getMontant() == null || dto.getMontant() <= 0) {
            throw new BusinessException(ErrorMessages.MONTANT_MUST_BE_POSITIVE);
        }
        if (dto.getTrimestre() == null || dto.getTrimestre() < 1 || dto.getTrimestre() > 4) {
            throw new BusinessException(ErrorMessages.TRIMESTRE_INVALID);
        }
        exerciceControle.assertDateRenseignee(dto.getDateLiquidation());

        // Vérification de l'ouverture du trimestre (Contrôle OD) : un trimestre introuvable est refusé
        String libelleTrimestre = "T" + dto.getTrimestre();
        Trimestre trimestreObj = trimestreRepository
                .findByLibelleAndAnnee(libelleTrimestre, ligne.getExercice().getAnnee())
                .orElseThrow(() -> new BusinessException(ErrorMessages.TRIMESTRE_NOT_FOUND));

        // Statut relu après le verrou : la clôture a pu passer entre-temps
        assertTrimestreOuvert(rowLocker.lock(trimestreObj), libelleTrimestre);
        // Prestataire verrouillé après le trimestre (et la liquidation en modification), puis relu : une suppression
        // ou une désactivation simultanée attend la fin de cette saisie, ou la saisie la voit après le verrou.
        if (prestataire != null) {
            rowLocker.lock(prestataire);
            assertPrestataireSaisissable(prestataire, prestataireActuel);
        }
        long disponible = getDisponible(ligne);
        if (dto.getMontant() > disponible) {
            throw new BusinessException(String.format(ErrorMessages.CREDIT_MANQUANT_LIQUIDATION, Montants.format(CalculMontants.retirer(dto.getMontant(), disponible))));
        }
        return prestataire;
    }

    /** Prestataire non supprimé et actif ; un inactif reste accepté s'il est déjà porté par le brouillon (prestataireActuel). */
    private void assertPrestataireSaisissable(Prestataire prestataire, Prestataire prestataireActuel) {
        if (Boolean.TRUE.equals(prestataire.getDeleted())) {
            throw new ResourceNotFoundException(ErrorMessages.PRESTATAIRE_NOT_FOUND);
        }
        boolean inchange = prestataireActuel != null
                && prestataireActuel.getPublicId().equals(prestataire.getPublicId());
        if (!inchange && !Boolean.TRUE.equals(prestataire.getActive())) {
            throw new BusinessException(ErrorMessages.PRESTATAIRE_INACTIVE);
        }
    }

    /** Contrôle OD : appliqué à la création et à la modification, pas aux changements de statut. */
    private void assertTrimestreOuvert(Trimestre trimestreObj, String libelleTrimestre) {
        var statut = trimestreObj.getStatut();
        if (statut == com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut.CLOTURE) {
            throw new BusinessException(String.format(ErrorMessages.LIQUIDATION_TRIMESTRE_CLOTURE, libelleTrimestre));
        }
        if (statut != com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut.OUVERT) {
            throw new BusinessException(String.format(ErrorMessages.LIQUIDATION_TRIMESTRE_NON_OUVERT, libelleTrimestre));
        }
    }

    private long getDisponible(LigneBudgetaire ligne) {
        // Vérification du disponible (hors liquidations C1/C2/C3A en attente)
        long totalExec = ligne.getMontantExecute() != null ? ligne.getMontantExecute() : 0L;
        return CalculMontants.retirer(ligne.getMontantPrevisionnel(), totalExec);
    }

    // ── Mise à jour — uniquement en C1 ───────────────────────────────────────
    public LiquidationDTO update(String publicId, LiquidationDTO dto) {
        Liquidation lue = repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        // Ordre de RowLocker : l'exercice avant la liquidation (validerSaisie le reprend, sans effet en double)
        rowLocker.lock(lue.getLigneBudgetaire().getExercice());
        Liquidation liq = rowLocker.lock(lue);
        directionScope.assertCanAccess(liq.getLigneBudgetaire().getDirection());

        if (!"C1".equals(liq.getStatut().getCode())) {
            throw new BusinessException(ErrorMessages.LIQUIDATION_NOT_DRAFT_UPDATE);
        }

        // Ligne et type ne sont pas modifiables : on revalide la saisie sur ceux de la liquidation
        Prestataire prestataire = validerSaisie(dto, liq.getTypeLiquidation(), liq.getLigneBudgetaire(), liq.getPrestataire());

        Long ancienMontant = liq.getMontant();

        // Mettre à jour les champs modifiables
        liq.setMontant(dto.getMontant());
        liq.setTrimestre(dto.getTrimestre());
        liq.setDateLiquidation(dto.getDateLiquidation());
        liq.setNumeroBonCommande(dto.getNumeroBonCommande());
        liq.setNumeroBonLivraison(dto.getNumeroBonLivraison());
        liq.setNumeroFacture(dto.getNumeroFacture());
        liq.setAutrePiece(dto.getAutrePiece());
        liq.setObservation(dto.getObservation());
        // Cohérence avec le type : prestataire OU bénéficiaire, jamais les deux
        liq.setPrestataire(prestataire);
        liq.setBeneficiaire(prestataire == null ? dto.getBeneficiaire() : null);
        liq.setObjet(prestataire != null ? dto.getObjet().trim() : null);
        // Une pièce qui a un fichier garde son numéro
        pieceJustificativeService.verifierNumeros(liq);

        Liquidation saved = repository.save(liq);
        auditService.logAction("UPDATE", "LIQUIDATION", publicId, "Modification brouillon " + Limites.tronquer(liq.getReference(), 50)
                + " | Montant : " + Montants.format(ancienMontant) + " → " + Montants.format(saved.getMontant()) + " FCFA", AuditLog.ActionStatus.SUCCESS);
        return mapper.toDto(saved);
    }

    // ── Suppression — uniquement en C1 ───────────────────────────────────────
    public void delete(String publicId) {
        Liquidation liq = rowLocker.lock(repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND)));
        directionScope.assertCanAccess(liq.getLigneBudgetaire().getDirection());

        if (!"C1".equals(liq.getStatut().getCode())) {
            throw new BusinessException(ErrorMessages.LIQUIDATION_NOT_DRAFT_DELETE);
        }

        pieceJustificativeService.retirerToutes(liq);
        repository.delete(liq);
        auditService.logAction("DELETE", "LIQUIDATION", publicId,
                "Suppression brouillon " + Limites.tronquer(liq.getReference(), 50)
                        + " | Montant : " + Montants.format(liq.getMontant()) + " FCFA", AuditLog.ActionStatus.SUCCESS);
    }

    // ── Changement de statut (circuit de validation) ─────────────────────────
    public LiquidationDTO changerStatut(String publicId, String code, String motif) {
        Liquidation liq = rowLocker.lock(repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND)));
        directionScope.assertCanAccess(liq.getLigneBudgetaire().getDirection());

        LiquidationStatut newStatut = statutRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException(String.format(ErrorMessages.STATUT_NOT_FOUND, code)));

        String from = liq.getStatut().getCode();
        Limites.assertMotifValide(motif);
        transitionAuditor.verifier(TRANSITIONS, "LIQUIDATION", publicId, from, code, motif);
        if (STATUTS_VALIDATION.contains(code)) {
            propreDossierAuditor.verifier(liq, "LIQUIDATION", publicId, ErrorMessages.PROPRE_DOSSIER_INTERDIT, "la liquidation " + liq.getReference());
        }
        // Tout avancement vers l'approbation exige un exercice ouvert ; seuls les rejets restent permis
        if (!STATUTS_REJET.contains(code)) {
            exerciceControle.assertOuvert(liq.getLigneBudgetaire().getExercice());
        }
        boolean decisionTGE = STATUT_ATTENTE_TGE.equals(from);

        // À la validation OP (C4A) : imputer le montant sur la ligne budgétaire
        // ET enregistrer un débit automatique sur le Compte Fonds d'Équipement
        if ("C4A".equals(code)) {
            LiquidationDTO enAttente = imputerEtDebiter(liq, decisionTGE);
            if (enAttente != null) return enAttente;
        }

        liq.setStatut(newStatut);
        if (STATUT_REFUS_TGE.equals(code)) {
            liq.setMotifRejet(String.format(ErrorMessages.MOTIF_REFUS_DEPASSEMENT, motif.trim()));
        } else if (STATUTS_REJET.contains(code) && motif != null && !motif.isBlank()) {
            liq.setMotifRejet(motif);
        }

        Liquidation saved = repository.save(liq);
        auditService.logAction("UPDATE", "LIQUIDATION", publicId,
                "Statut → " + code + (motif != null ? " | Motif : " + motif : ""),
                AuditLog.ActionStatus.SUCCESS);
        return mapper.toDto(saved);
    }

    /**
     * Approbation (C4A) : impute le montant sur la ligne budgétaire et débite le compte de réserve.
     * Renvoie la liquidation mise en attente du TGE si le solde est insuffisant (rien n'est imputé), sinon null.
     */
    private LiquidationDTO imputerEtDebiter(Liquidation liq, boolean decisionTGE) {
        LigneBudgetaire ligne = rowLocker.lock(liq.getLigneBudgetaire());
        // Statut relu après le verrou : la ligne a pu quitter D4A entre-temps
        if (ligne.getStatut() == null || !"D4A".equals(ligne.getStatut().getCode())) {
            throw new BusinessException(ErrorMessages.LIGNE_NOT_ADOPTED);
        }
        long totalExec = ligne.getMontantExecute() != null ? ligne.getMontantExecute() : 0L;
        long disponible = CalculMontants.retirer(ligne.getMontantPrevisionnel(), totalExec);
        if (liq.getMontant() > disponible) {
            throw new BusinessException(String.format(ErrorMessages.MONTANT_INSUFFISANT_APPROBATION, Montants.format(disponible)));
        }

        // Solde du compte de réserve insuffisant : rien n'est imputé, la demande part au TGE
        long solde = compteReserveService.lireSoldeVerrouille(ligne.getExercice().getPublicId());
        if (!decisionTGE && liq.getMontant() > solde) {
            return mettreEnAttenteTGE(liq, solde);
        }

        ligne.setMontantExecute(CalculMontants.ajouter(totalExec, liq.getMontant()));
        ligneRepository.save(ligne);

        // Débit automatique sur le CFR de l'exercice concerné. Libellé : ce que paie la liquidation
        // (objet d'une prestation externe, nature d'une dépense interne). Ni prestataire ni détails :
        // la référence (colonne à part) mène à la liquidation ; le dépassement est un indicateur.
        String libelleDebit;
        if (liq.getPrestataire() == null) {
            libelleDebit = liq.getBeneficiaire();
        } else if (liq.getObjet() != null && !liq.getObjet().isBlank()) {
            libelleDebit = liq.getObjet().trim();
        } else { // liquidation saisie avant le champ objet
            libelleDebit = "Liquidation T" + liq.getTrimestre() + " - " + ligne.getNomenclature().getCode();
        }
        libelleDebit = Limites.tronquer(libelleDebit, Limites.LIBELLE_OPERATION_MAX);
        compteReserveService.enregistrerDebitLiquidation(
                ligne.getExercice().getPublicId(),
                liq.getMontant(),
                libelleDebit,
                liq.getReference(),
                decisionTGE);
        return null;
    }

    private LiquidationDTO mettreEnAttenteTGE(Liquidation liq, long solde) {
        LiquidationStatut attente = statutRepository.findByCode(STATUT_ATTENTE_TGE)
                .orElseThrow(() -> new BusinessException(String.format(ErrorMessages.STATUT_NOT_FOUND, STATUT_ATTENTE_TGE)));
        liq.setStatut(attente);
        Liquidation saved = repository.save(liq);
        auditService.logAction("UPDATE", "LIQUIDATION", liq.getPublicId(),
                String.format("Statut → %s | Solde du compte Fonds d'Équipement (%s FCFA) insuffisant pour %s FCFA : "
                        + "demande d'autorisation de dépassement transmise au TGE",
                        STATUT_ATTENTE_TGE, Montants.format(solde), Montants.format(liq.getMontant())),
                AuditLog.ActionStatus.SUCCESS);
        return mapper.toDto(saved);
    }

    // ── Changement de statut en masse ─────────────────────────────────────────
    public List<LiquidationDTO> bulkChangerStatut(List<String> ids, String code) {
        List<LiquidationDTO> traitees = new ArrayList<>();
        TraitementParLot.toutOuRien(ids, this::libelleLiquidation, id -> traitees.add(changerStatut(id, code, null)));
        return traitees;
    }

    private String libelleLiquidation(String publicId) {
        return "Liquidation " + repository.findByPublicId(publicId).map(Liquidation::getReference).orElse(publicId);
    }

    // ── Demandes d'autorisation de dépassement (TGE) ──────────────────────────
    @Transactional(readOnly = true)
    public List<LiquidationDTO> getDemandesDepassement(String exerciceId) {
        return findByStatutEtExercice(STATUT_ATTENTE_TGE, exerciceId, true);
    }

    /** Les plus récents d'abord. */
    @Transactional(readOnly = true)
    public List<LiquidationDTO> getDepassementsRefuses(String exerciceId) {
        return findByStatutEtExercice(STATUT_REFUS_TGE, exerciceId, false);
    }

    private List<LiquidationDTO> findByStatutEtExercice(String statut, String exerciceId, boolean plusAnciensDabord) {
        // Utilisateur rattaché à une direction : uniquement les dossiers de sa direction
        String scopedDirectionId = directionScope.resolveFilter(null);
        Specification<Liquidation> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("statut").get("code"), statut));
            if (exerciceId != null && !exerciceId.isBlank())
                predicates.add(cb.equal(root.get("ligneBudgetaire").get("exercice").get("publicId"), exerciceId));
            if (scopedDirectionId != null && !scopedDirectionId.isBlank())
                predicates.add(cb.equal(root.get("ligneBudgetaire").get("direction").get("publicId"), scopedDirectionId));
            query.orderBy(plusAnciensDabord ? cb.asc(root.get("updatedAt")) : cb.desc(root.get("updatedAt")));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return repository.findAll(spec).stream().map(mapper::toDto).toList();
    }

    // ── Lecture ───────────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public Page<LiquidationDTO> getAll(String exerciceId, List<String> statutCodes,
                                       String directionId, Integer trimestre, String recherche,
                                       Pageable pageable) {
        String scopedDirectionId = directionScope.resolveFilter(directionId);
        Specification<Liquidation> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (exerciceId != null && !exerciceId.isBlank())
                predicates.add(cb.equal(root.get("ligneBudgetaire").get("exercice").get("publicId"), exerciceId));
            // Un ou plusieurs statuts (un onglet de l'écran en regroupe plusieurs)
            if (statutCodes != null && !statutCodes.isEmpty())
                predicates.add(root.get("statut").get("code").in(statutCodes));
            if (scopedDirectionId != null && !scopedDirectionId.isBlank())
                predicates.add(cb.equal(root.get("ligneBudgetaire").get("direction").get("publicId"), scopedDirectionId));
            if (trimestre != null)
                predicates.add(cb.equal(root.get("trimestre"), trimestre));
            if (recherche != null && !recherche.isBlank())
                predicates.add(correspondARecherche(root, cb, recherche));
            // Tri par défaut : rang du statut dans le circuit, puis les plus récentes.
            // Pas d'ORDER BY dans la requête de comptage de la pagination.
            if (!Long.class.equals(query.getResultType())) {
                CriteriaBuilder.Case<Integer> rang = cb.selectCase();
                for (int i = 0; i < ORDRE_STATUTS.size(); i++)
                    rang = rang.when(cb.equal(root.get("statut").get("code"), ORDRE_STATUTS.get(i)), i);
                query.orderBy(cb.asc(rang.otherwise(ORDRE_STATUTS.size())),
                        cb.desc(root.get("dateLiquidation")), cb.desc(root.get("id")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return repository.findAll(spec, triAutorise(pageable)).map(mapper::toDto);
    }

    /** Longueur maximale prise en compte pour la recherche libre (au-delà, le texte est tronqué). */
    private static final int RECHERCHE_MAX = 100;

    /** Référence, objet, nature de la dépense, prestataire (raison sociale, nom, prénom) ou code de la ligne. */
    private static Predicate correspondARecherche(jakarta.persistence.criteria.Root<Liquidation> root,
                                                  CriteriaBuilder cb, String recherche) {
        String texte = recherche.length() > RECHERCHE_MAX ? recherche.substring(0, RECHERCHE_MAX) : recherche;
        String motif = LikeEscaper.contains(texte);
        char esc = LikeEscaper.ESCAPE;
        jakarta.persistence.criteria.Join<Liquidation, Prestataire> prestataire =
                root.join("prestataire", jakarta.persistence.criteria.JoinType.LEFT);
        return cb.or(
                cb.like(cb.lower(root.get("reference")), motif, esc),
                cb.like(cb.lower(root.get("objet")), motif, esc),
                cb.like(cb.lower(root.get("beneficiaire")), motif, esc),
                cb.like(cb.lower(prestataire.get("denominationSociale")), motif, esc),
                cb.like(cb.lower(prestataire.get("nom")), motif, esc),
                cb.like(cb.lower(prestataire.get("prenom")), motif, esc),
                cb.like(cb.lower(root.get("ligneBudgetaire").get("nomenclature").get("code")), motif, esc));
    }

    /**
     * Liste blanche des tris : une propriété inconnue donnerait une erreur 500 côté base.
     * Hors liste, ou sans tri, les plus récentes d'abord.
     */
    private static Pageable triAutorise(Pageable pageable) {
        List<Sort.Order> ordres = pageable.getSort().stream()
                .filter(o -> TRIS_AUTORISES.contains(o.getProperty()))
                .toList();
        // Sans tri demandé : non trié ici, l'ordre par défaut est posé par la Specification
        Sort tri = ordres.isEmpty() ? Sort.unsorted() : Sort.by(ordres);
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), tri);
    }

    @Transactional(readOnly = true)
    public List<LiquidationDTO> getByLigne(String lignePublicId) {
        LigneBudgetaire ligne = ligneRepository.findByPublicId(lignePublicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        directionScope.assertCanAccess(ligne.getDirection());
        return repository.findAllByLigneBudgetaireOrderByDateLiquidationDesc(ligne)
                .stream().map(mapper::toDto).collect(Collectors.toList());
    }

    // ── Utilitaires ───────────────────────────────────────────────────────────
    private long sum(Long... vals) {
        long s = 0;
        for (Long v : vals) if (v != null) s += v;
        return s;
    }
}


