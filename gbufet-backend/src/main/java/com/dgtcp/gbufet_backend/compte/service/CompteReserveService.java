package com.dgtcp.gbufet_backend.compte.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.repository.ExerciceBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.service.ExerciceControle;
import com.dgtcp.gbufet_backend.compte.dto.CompteReserveDTO;
import com.dgtcp.gbufet_backend.compte.dto.OperationCompteDTO;
import com.dgtcp.gbufet_backend.compte.mapper.OperationCompteMapper;
import com.dgtcp.gbufet_backend.compte.model.CompteReserve;
import com.dgtcp.gbufet_backend.compte.model.OperationCompte;
import com.dgtcp.gbufet_backend.compte.model.TypeOperation;
import com.dgtcp.gbufet_backend.compte.repository.CompteReserveRepository;
import com.dgtcp.gbufet_backend.compte.repository.OperationCompteRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.util.CalculMontants;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import com.dgtcp.gbufet_backend.shared.util.Limites;
import com.dgtcp.gbufet_backend.shared.workflow.PropreDossierAuditor;
import com.dgtcp.gbufet_backend.shared.util.Montants;
import com.dgtcp.gbufet_backend.shared.util.TraitementParLot;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class CompteReserveService {

    private final CompteReserveRepository compteRepository;
    private final OperationCompteRepository operationRepository;
    private final ExerciceBudgetaireRepository exerciceRepository;
    private final OperationCompteMapper operationMapper;
    private final AuditService auditService;
    private final RowLocker rowLocker;
    private final ExerciceControle exerciceControle;
    private final PropreDossierAuditor propreDossierAuditor;

    // ── Lit le compte de l'exercice (sans le créer) ────────────────────────

    /** Compte absent : compte vide (solde 0), rien n'est écrit ; il est créé au premier mouvement ou au report. */
    @Transactional(readOnly = true)
    public CompteReserveDTO getByExercice(String exercicePublicId) {
        return find(exercicePublicId).map(this::toDto).orElseGet(() -> compteVide(exercicePublicId));
    }

    /**
     * Verrouille le compte de l'exercice jusqu'à la fin de la transaction et renvoie son solde à jour :
     * à utiliser quand une décision dépend du solde (approbation d'une liquidation).
     */
    public long lireSoldeVerrouille(String exercicePublicId) {
        return find(exercicePublicId).map(compte -> rowLocker.lock(compte).getSolde()).orElse(0L);
    }

    // ── Créer une opération (Brouillon FR1) ───────────────────────────────

    public OperationCompteDTO creerOperation(String exercicePublicId, OperationCompteDTO dto) {
        CompteReserve compte = findOrCreate(exercicePublicId);

        validerSaisie(dto, compte);

        // Pour un brouillon, les soldes ne changent pas encore
        long soldeActuel = compte.getSolde();

        OperationCompte op = OperationCompte.builder()
                .compteReserve(compte)
                .typeOperation(dto.getTypeOperation())
                .montant(dto.getMontant())
                .libelle(dto.getLibelle().trim())
                .reference(dto.getReference())
                .dateOperation(dto.getDateOperation())
                .soldeAvant(soldeActuel)
                .soldeApres(soldeActuel)
                .statutCode("FR1")
                .build();

        OperationCompte saved = operationRepository.save(op);
        auditService.logAction(
                "SAISIE_OPER_FR", "COMPTE_RESERVE", saved.getPublicId(),
                "Saisie d'une opération de " + dto.getMontant() + " FCFA (" + dto.getTypeOperation() + ") — " + dto.getLibelle(),
                AuditLog.ActionStatus.SUCCESS);

        return operationMapper.toDto(saved);
    }

    // ── Modifier une opération (Seulement si FR1) ─────────────────────────

    public OperationCompteDTO modifierOperation(String publicId, OperationCompteDTO dto) {
        OperationCompte op = rowLocker.lock(operationRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Opération introuvable")));

        if (!"FR1".equals(op.getStatutCode())) {
            throw new BusinessException("Impossible de modifier une opération déjà soumise ou validée.");
        }

        validerSaisie(dto, op.getCompteReserve());
        long ancienMontant = op.getMontant();

        op.setTypeOperation(dto.getTypeOperation());
        op.setMontant(dto.getMontant());
        op.setLibelle(dto.getLibelle().trim());
        op.setReference(dto.getReference());
        op.setDateOperation(dto.getDateOperation());

        OperationCompte saved = operationRepository.save(op);
        auditService.logAction(
                "MODIF_OPER_FR", "COMPTE_RESERVE", saved.getPublicId(),
                "Modification de l'opération en brouillon | Montant : " + Montants.format(ancienMontant)
                        + " → " + Montants.format(saved.getMontant()) + " FCFA",
                AuditLog.ActionStatus.SUCCESS);

        return operationMapper.toDto(saved);
    }

    // ── Supprimer une opération (Seulement si FR1) ───────────────────────

    public void supprimerOperation(String publicId) {
        OperationCompte op = rowLocker.lock(operationRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Opération introuvable")));

        if (!"FR1".equals(op.getStatutCode())) {
            throw new BusinessException("Impossible de supprimer une opération déjà soumise ou validée.");
        }

        operationRepository.delete(op);
        auditService.logAction(
                "SUPPR_OPER_FR", "COMPTE_RESERVE", publicId,
                "Suppression de l'opération en brouillon | Réf. : " + (op.getReference() == null || op.getReference().isBlank() ? "aucune" : Limites.tronquer(op.getReference(), 50))
                        + " | Libellé : " + Limites.tronquer(op.getLibelle(), Limites.LIBELLE_OPERATION_MAX)
                        + " | Montant : " + Montants.format(op.getMontant()) + " FCFA",
                AuditLog.ActionStatus.SUCCESS);
    }

    // ── Soumettre des opérations (FR1 -> FR2) ─────────────────────────────

    public void soumettreOperations(List<String> publicIds) {
        if (publicIds == null || publicIds.isEmpty()) return;
        TraitementParLot.toutOuRien(publicIds, this::libelleOperation, this::soumettreOperation);
    }

    private void soumettreOperation(String publicId) {
        OperationCompte op = rowLocker.lock(findOperation(publicId));

        if (!"FR1".equals(op.getStatutCode())) {
            throw new BusinessException("Elle n'est pas à l'état Brouillon.");
        }
        exerciceControle.assertOuvert(op.getCompteReserve().getExercice());

        op.setStatutCode("FR2");
        operationRepository.save(op);

        auditService.logAction(
                "SOUMIS_OPER_FR", "COMPTE_RESERVE", op.getPublicId(),
                "Opération soumise pour validation par le CDCF",
                AuditLog.ActionStatus.SUCCESS);
    }

    // ── Valider des opérations (FR2 -> FR3A) et impacter le solde ──────────

    public void validerOperations(List<String> publicIds) {
        if (publicIds == null || publicIds.isEmpty()) return;
        TraitementParLot.toutOuRien(publicIds, this::libelleOperation, this::validerOperation);
    }

    /** Opération puis compte verrouillés : ni double validation, ni solde écrasé par un débit simultané. */
    private void validerOperation(String publicId) {
        OperationCompte op = rowLocker.lock(findOperation(publicId));

        if (!"FR2".equals(op.getStatutCode())) {
            throw new BusinessException("Elle n'est pas en attente de validation.");
        }
        propreDossierAuditor.verifier(op, "OPERATION_COMPTE", op.getPublicId(), ErrorMessages.PROPRE_DOSSIER_INTERDIT, "l'opération « " + op.getLibelle() + " »");
        exerciceControle.assertOuvert(op.getCompteReserve().getExercice());

        CompteReserve compte = rowLocker.lock(op.getCompteReserve());
        long soldeAvant = compte.getSolde();

        if (op.getTypeOperation() == TypeOperation.DEBIT && op.getMontant() > soldeAvant) {
            throw new BusinessException(String.format(ErrorMessages.SOLDE_INSUFFISANT_DEBIT,
                    Montants.format(soldeAvant), Montants.format(op.getMontant())));
        }

        long soldeApres = op.getTypeOperation() == TypeOperation.CREDIT
                ? CalculMontants.ajouter(soldeAvant, op.getMontant())
                : CalculMontants.retirer(soldeAvant, op.getMontant());

        // Mettre à jour le solde du compte Fonds d'Équipement
        compte.setSolde(soldeApres);
        compteRepository.save(compte);

        // Mettre à jour les soldes historiques de l'opération
        op.setSoldeAvant(soldeAvant);
        op.setSoldeApres(soldeApres);
        op.setStatutCode("FR3A");
        op.setDateComptabilisation(Instant.now());
        operationRepository.save(op);

        auditService.logAction(
                "VALID_OPER_FR", "COMPTE_RESERVE", op.getPublicId(),
                "Opération validée par le TGE. Solde mis à jour.",
                AuditLog.ActionStatus.SUCCESS);
    }

    private OperationCompte findOperation(String publicId) {
        return operationRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Opération introuvable."));
    }

    private String libelleOperation(String publicId) {
        return "Opération " + operationRepository.findByPublicId(publicId)
                .map(OperationCompte::getLibelle)
                .map(libelle -> "« " + libelle + " »")
                .orElse(publicId);
    }

    // ── Rejeter des opérations (FR2 -> FR3B) ──────────────────────────────

    public void rejeterOperations(List<String> publicIds, String motif) {
        if (publicIds == null || publicIds.isEmpty()) return;
        // Rejet individuel et motivé (miroir de l'écran Relevé)
        if (publicIds.size() > 1) {
            throw new BusinessException(ErrorMessages.REJET_INDIVIDUEL);
        }
        if (motif == null || motif.isBlank()) {
            throw new BusinessException(ErrorMessages.MOTIF_REJET_REQUIRED);
        }
        Limites.assertMotifValide(motif);

        for (String publicId : publicIds) {
            OperationCompte op = rowLocker.lock(findOperation(publicId));

            if (!"FR2".equals(op.getStatutCode())) {
                throw new BusinessException("L'opération " + op.getLibelle() + " n'est pas en attente de validation.");
            }

            op.setStatutCode("FR3B");
            if (motif != null && !motif.isBlank()) {
                op.setMotifRejet(motif.trim());
            }
            operationRepository.save(op);

            auditService.logAction(
                    "REJET_OPER_FR", "COMPTE_RESERVE", op.getPublicId(),
                    "Opération rejetée par le TGE" + (motif != null && !motif.isBlank() ? " | Motif : " + motif : ""),
                    AuditLog.ActionStatus.SUCCESS);
        }
    }

    // ── Relevé (opérations récentes, paginées, filtrées par statut) ───────

    @Transactional(readOnly = true)
    public Page<OperationCompteDTO> getReleve(String exercicePublicId, String statutCode, Pageable pageable) {
        CompteReserve compte = find(exercicePublicId).orElse(null);
        if (compte == null) return Page.empty(pageable);
        // Par défaut, uniquement les opérations validées
        List<String> statuts = statutCode != null && !statutCode.isBlank()
                ? List.of(statutCode.split(","))
                : List.of("FR3A");
        return operationRepository.findByCompteReserveAndStatutCodeIn(compte, statuts, ordreDuReleve(pageable))
                .map(operationMapper::toDto);
    }

    // ── Historique avec filtres ────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<OperationCompteDTO> getHistorique(String exercicePublicId,
                                                   LocalDate dateDebut, LocalDate dateFin,
                                                   TypeOperation type, String statutCode, Pageable pageable) {
        CompteReserve compte = find(exercicePublicId).orElse(null);
        if (compte == null) return Page.empty(pageable);
        Specification<OperationCompte> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("compteReserve"), compte));
            if (dateDebut != null) predicates.add(cb.greaterThanOrEqualTo(root.get("dateOperation"), dateDebut));
            if (dateFin   != null) predicates.add(cb.lessThanOrEqualTo(root.get("dateOperation"), dateFin));
            if (type      != null) predicates.add(cb.equal(root.get("typeOperation"), type));
            
            // Si aucun statutCode n'est fourni, on prend les opérations validées par défaut pour le relevé historique
            String effectiveStatut = (statutCode != null && !statutCode.isBlank()) ? statutCode : "FR3A";
            if (effectiveStatut.contains(",")) {
                List<String> statuses = List.of(effectiveStatut.split(","));
                predicates.add(root.get("statutCode").in(statuses));
            } else {
                predicates.add(cb.equal(root.get("statutCode"), effectiveStatut));
            }
            
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return operationRepository.findAll(spec, ordreDuReleve(pageable)).map(operationMapper::toDto);
    }

    /**
     * D'abord le statut dans l'ordre du circuit (FR1 brouillon, FR2 soumise, FR3A validée, FR3B rejetée :
     * l'ordre alphabétique des codes est celui du circuit), pour que les opérations à traiter soient en
     * tête des onglets qui mélangent plusieurs statuts. Puis la dernière opération comptabilisée en tête :
     * dans le relevé (FR3A seul), chaque solde « avant » est le solde « après » de la ligne du dessous.
     * Le tri demandé par le client est ignoré.
     */
    private static Pageable ordreDuReleve(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(
                Sort.Order.asc("statutCode"),
                Sort.Order.desc("dateComptabilisation").nullsFirst(),
                Sort.Order.desc("createdAt")));
    }

    // ── Débit automatique lors de l'adoption d'une liquidation (C4A) ─────

    /**
     * Enregistre un débit sur le Compte Fonds d'Équipement à la suite de l'adoption
     * d'une liquidation par l'Ordonnateur Principal (passage au statut C4A).
     * Le solde n'est pas contrôlé ici : un débit qui le dépasse n'arrive qu'après autorisation
     * du TGE (statut C4T, cf. LiquidationService) et rend alors le solde négatif :
     * {@code depassementAutorise} le marque sur l'opération.
     */
    public void enregistrerDebitLiquidation(String exercicePublicId, long montant,
                                             String libelle, String reference,
                                             boolean depassementAutorise) {
        CompteReserve compte = rowLocker.lock(findOrCreate(exercicePublicId));

        long soldeAvant = compte.getSolde();
        long soldeApres = CalculMontants.retirer(soldeAvant, montant);

        compte.setSolde(soldeApres);
        compteRepository.save(compte);

        OperationCompte op = OperationCompte.builder()
                .compteReserve(compte)
                .typeOperation(TypeOperation.DEBIT)
                .montant(montant)
                .libelle(Limites.tronquer(libelle, Limites.LIBELLE_OPERATION_MAX))
                .reference(reference)
                .dateOperation(LocalDate.now())
                .soldeAvant(soldeAvant)
                .soldeApres(soldeApres)
                .statutCode("FR3A") // Directement validé et effectif
                .depassementAutorise(depassementAutorise)
                .dateComptabilisation(Instant.now())
                .build();

        OperationCompte saved = operationRepository.save(op);
        auditService.logAction(
                "DEBIT_LIQUIDATION", "COMPTE_RESERVE", saved.getPublicId(),
                "Débit automatique — " + libelle + " (" + montant + " FCFA)",
                AuditLog.ActionStatus.SUCCESS);
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    /**
     * Contrôles de saisie communs à la création et à la modification (miroir du formulaire) :
     * exercice ouvert, date obligatoire.
     * Le débit est aussi revérifié à la validation (FR2 → FR3A), le solde ayant pu évoluer.
     */
    private void validerSaisie(OperationCompteDTO dto, CompteReserve compte) {
        // Verrou de l'exercice : sa clôture simultanée attend cette saisie et la compte
        exerciceControle.assertOuvert(rowLocker.lock(compte.getExercice()));
        exerciceControle.assertDateRenseignee(dto.getDateOperation());
        if (dto.getMontant() == null || dto.getMontant() <= 0) {
            throw new BusinessException(ErrorMessages.MONTANT_MUST_BE_POSITIVE);
        }
        if (dto.getTypeOperation() == null) {
            throw new BusinessException(ErrorMessages.OPERATION_TYPE_REQUIRED);
        }
        if (dto.getLibelle() == null || dto.getLibelle().isBlank()) {
            throw new BusinessException(ErrorMessages.LIBELLE_REQUIRED);
        }
        if (dto.getLibelle().trim().length() < 3) {
            throw new BusinessException(ErrorMessages.FIELD_MIN_3_CHARS);
        }
        if (dto.getLibelle().trim().length() > Limites.LIBELLE_OPERATION_MAX) {
            throw new BusinessException(ErrorMessages.LIBELLE_TOO_LONG);
        }
        if (dto.getTypeOperation() == TypeOperation.DEBIT && dto.getMontant() > compte.getSolde()) {
            throw new BusinessException(String.format(ErrorMessages.DEBIT_SUPERIEUR_SOLDE, Montants.format(dto.getMontant()), Montants.format(compte.getSolde())));
        }
    }

    /** Lecture seule : le compte existant, ou rien (l'exercice doit exister). */
    private Optional<CompteReserve> find(String exercicePublicId) {
        Optional<CompteReserve> compte = compteRepository.findByExercice_PublicId(exercicePublicId);
        if (compte.isEmpty() && exerciceRepository.findByPublicId(exercicePublicId).isEmpty()) {
            throw new ResourceNotFoundException(ErrorMessages.EXERCICE_NOT_FOUND);
        }
        return compte;
    }

    private CompteReserveDTO compteVide(String exercicePublicId) {
        ExerciceBudgetaire exercice = exerciceRepository.findByPublicId(exercicePublicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.EXERCICE_NOT_FOUND));
        return CompteReserveDTO.builder()
                .exercicePublicId(exercice.getPublicId())
                .exerciceAnnee(exercice.getAnnee())
                .exerciceLibelle(exercice.getLibelle())
                .solde(0L)
                .totalCredits(0L)
                .totalDebits(0L)
                .build();
    }

    /** Écriture : crée le compte au premier mouvement (saisie d'une opération, débit d'une liquidation). */
    private CompteReserve findOrCreate(String exercicePublicId) {
        return compteRepository.findByExercice_PublicId(exercicePublicId)
                .orElseGet(() -> {
                    ExerciceBudgetaire exercice = exerciceRepository.findByPublicId(exercicePublicId)
                            .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.EXERCICE_NOT_FOUND));
                    try {
                        return compteRepository.save(
                                CompteReserve.builder().exercice(exercice).solde(0L).build());
                    } catch (DataIntegrityViolationException e) {
                        return compteRepository.findByExercice_PublicId(exercicePublicId)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.EXERCICE_NOT_FOUND));
                    }
                });
    }

    private CompteReserveDTO toDto(CompteReserve c) {
        Long credits = operationRepository.sumByType(c, TypeOperation.CREDIT);
        Long debits  = operationRepository.sumByType(c, TypeOperation.DEBIT);
        return CompteReserveDTO.builder()
                .publicId(c.getPublicId())
                .exercicePublicId(c.getExercice().getPublicId())
                .exerciceAnnee(c.getExercice().getAnnee())
                .exerciceLibelle(c.getExercice().getLibelle())
                .solde(c.getSolde())
                .totalCredits(credits != null ? credits : 0L)
                .totalDebits(debits != null ? debits : 0L)
                .build();
    }
}


