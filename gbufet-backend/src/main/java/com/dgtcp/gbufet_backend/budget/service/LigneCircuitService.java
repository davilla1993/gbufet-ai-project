package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.model.BudgetStatus;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.repository.BudgetStatusRepository;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.security.DirectionScope;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import com.dgtcp.gbufet_backend.shared.util.Limites;
import com.dgtcp.gbufet_backend.shared.util.TraitementParLot;
import com.dgtcp.gbufet_backend.shared.workflow.PropreDossierAuditor;
import com.dgtcp.gbufet_backend.shared.workflow.TransitionAuditor;
import com.dgtcp.gbufet_backend.shared.workflow.WorkflowTransitions;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Circuit de validation C1 des lignes budgétaires : changements de statut (unitaires ou par lot),
 * contrôle des transitions, historique et audit.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class LigneCircuitService {

        private final LigneBudgetaireRepository repository;
        private final BudgetStatusRepository statusRepository;
        private final AuditService auditService;
        private final DirectionScope directionScope;
        private final TransitionAuditor transitionAuditor;
        private final PropreDossierAuditor propreDossierAuditor;
        private final RowLocker rowLocker;
        private final ExerciceControle exerciceControle;
        private final LigneHistoriqueService historique;
        private final LigneSaisieRegles saisieRegles;

        // Circuit C1 — chaque transition exige TOUTES les permissions listées.
        private static final WorkflowTransitions TRANSITIONS = WorkflowTransitions.builder()
                        .allow("D0",  "D1",  "budget:submit")
                        .allow("D1",  "D2",  "budget:transmit")
                        .allow("D2",  "D3A", "budget:validate")
                        .allow("D2",  "D3B", "budget:validate")
                        .allow("D3A", "D4A", "budget:adopt")
                        .allow("D3A", "D4B", "budget:adopt")
                        .motifRequiredFor("D3B", "D4B")
                        .build();

        // Statuts qu'une ligne à montant nul ne peut pas atteindre. D0 → D1 reste autorisé à 0 :
        // les directions ne maîtrisent pas les prix, l'Agent Finances et Matériel les renseigne ensuite, et le
        // montant n'est exigé qu'à la soumission à l'OD (D1 → D2) et au-delà.
        private static final Set<String> STATUTS_PROGRESSION = Set.of("D2", "D3A", "D4A");

        // Statuts de validation et d'adoption : le créateur de la ligne ne peut pas les donner (rejets exclus).
        private static final Set<String> STATUTS_VALIDATION = Set.of("D3A", "D4A");

        @Transactional
        public void bulkChangerStatut(List<String> publicIds, String nouveauStatutCode) {
                if (publicIds == null || publicIds.isEmpty() || nouveauStatutCode == null) {
                        return;
                }
                Limites.assertLotValide(publicIds);

                BudgetStatus nextStatus = statusRepository.findByCode(nouveauStatutCode)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                String.format(ErrorMessages.STATUT_NOT_FOUND, nouveauStatutCode)));

                // Auteur de l'historique résolu une seule fois pour tout le lot
                LigneHistoriqueService.Auteur auteur = historique.auteurCourant();
                TraitementParLot.toutOuRien(triesParIdentifiant(publicIds), this::libelleLigne,
                                id -> changerStatutDansLot(id, nextStatus, nouveauStatutCode, auteur));
        }

        private void changerStatutDansLot(String id, BudgetStatus nextStatus, String nouveauStatutCode,
                        LigneHistoriqueService.Auteur auteur) {
                LigneBudgetaire ligne = rowLocker.lock(repository.findByPublicId(id)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND)));
                directionScope.assertCanAccess(ligne.getDirection());

                if (ligne.getStatut() == null) {
                        throw new BusinessException(
                                        "Statut invalide (vide). Veuillez contacter l'administrateur.");
                }

                String ancienStatut = ligne.getStatut().getCode();
                transitionAuditor.verifier(TRANSITIONS, "LIGNE_BUDGETAIRE", ligne.getPublicId(), ancienStatut, nouveauStatutCode, null);
                assertPasProprePrevision(ligne, nouveauStatutCode);
                assertExerciceAvancement(ligne, ancienStatut, nouveauStatutCode);
                assertMontantPositifSiProgression(ligne, nouveauStatutCode);
                ligne.setStatut(nextStatus);
                ligne.setMotifRejet(null);
                if ("D4A".equals(nouveauStatutCode)) {
                        ligne.figerMontantInitial();
                }
                repository.save(ligne);
                historique.enregistrerTransition(ligne, ancienStatut, null, auteur);

                auditService.logAction("UPDATE_STATUS", "LIGNE_BUDGETAIRE", id,
                                "Changement statut: " + ancienStatut + " -> " + nouveauStatutCode,
                                AuditLog.ActionStatus.SUCCESS);
        }

        /** Visa (D3A) et adoption (D4A) interdits sur sa propre prévision ; les rejets (D3B, D4B) restent permis. */
        private void assertPasProprePrevision(LigneBudgetaire ligne, String nouveauStatutCode) {
                if (STATUTS_VALIDATION.contains(nouveauStatutCode)) {
                        propreDossierAuditor.verifier(ligne, "LIGNE_BUDGETAIRE", ligne.getPublicId(),
                                        ErrorMessages.PROPRE_DOSSIER_INTERDIT, "la ligne « " + ligne.getNomActivite() + " »");
                }
        }

        /** Verrous pris par identifiant croissant : deux lots qui se croisent ne peuvent pas s'interbloquer. */
        private List<String> triesParIdentifiant(List<String> publicIds) {
                return publicIds.stream()
                                .sorted(Comparator.comparingLong((String id) -> repository.findByPublicId(id)
                                                .map(LigneBudgetaire::getId).orElse(Long.MIN_VALUE)))
                                .toList();
        }

        private String libelleLigne(String publicId) {
                return "Ligne " + repository.findByPublicId(publicId)
                                .map(l -> l.getNomenclature().getCode() + " — " + l.getNomActivite())
                                .orElse(publicId);
        }

        @Transactional
        public void changerStatut(String publicId, String nouveauStatutCode, String motif) {
                Limites.assertMotifValide(motif);
                LigneBudgetaire ligne = rowLocker.lock(repository.findByPublicId(publicId)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND)));
                directionScope.assertCanAccess(ligne.getDirection());

                // Validation de l'enveloppe désactivée en phase d'élaboration
                /*
                if (List.of("D2", "D3A", "D4A").contains(nouveauStatutCode)) {
                        checkEnveloppe(ligne);
                }
                */

                BudgetStatus status = statusRepository.findByCode(nouveauStatutCode)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                String.format(ErrorMessages.STATUT_NOT_FOUND, nouveauStatutCode)));

                String ancienStatut = ligne.getStatut().getCode();
                transitionAuditor.verifier(TRANSITIONS, "LIGNE_BUDGETAIRE", ligne.getPublicId(), ancienStatut, nouveauStatutCode, motif);
                assertPasProprePrevision(ligne, nouveauStatutCode);
                assertExerciceAvancement(ligne, ancienStatut, nouveauStatutCode);
                assertMontantPositifSiProgression(ligne, nouveauStatutCode);
                ligne.setStatut(status);
                if ("D4A".equals(nouveauStatutCode)) {
                        ligne.figerMontantInitial();
                }
                // Le motif n'a de sens que sur un rejet (D3B, D4B) : transmis ailleurs, il est ignoré
                boolean motifRetenu = LigneSaisieRegles.STATUTS_REJET.contains(nouveauStatutCode) && motif != null && !motif.isBlank();
                if (motifRetenu) {
                        ligne.setMotifRejet(motif.trim());
                }
                repository.save(ligne);
                historique.enregistrerTransition(ligne, ancienStatut, motifRetenu ? motif.trim() : null);

                String detail = "Changement statut: " + ancienStatut + " -> " + nouveauStatutCode
                                + (motifRetenu ? " | Motif: " + motif.trim() : "");
                auditService.logAction("UPDATE_STATUS", "LIGNE_BUDGETAIRE", publicId, detail,
                                AuditLog.ActionStatus.SUCCESS);
        }

        /** Avancement d'une ligne : exercice ouvert (seuls les rejets restent permis) et saisie ouverte pour D0 → D1. */
        private void assertExerciceAvancement(LigneBudgetaire ligne, String ancienStatut, String nouveauStatutCode) {
                if (!LigneSaisieRegles.STATUTS_REJET.contains(nouveauStatutCode)) {
                        exerciceControle.assertOuvert(ligne.getExercice());
                }
                if ("D0".equals(ancienStatut) && "D1".equals(nouveauStatutCode)) {
                        saisieRegles.assertSaisieOuverte(ligne.getExercice());
                }
        }

        private void assertMontantPositifSiProgression(LigneBudgetaire ligne, String nouveauStatutCode) {
                Long montant = ligne.getMontantPrevisionnel();
                // Négatif : jamais admis, quel que soit le statut visé (D0 → D1 compris)
                if (montant != null && montant < 0) {
                        throw new BusinessException(String.format(ErrorMessages.LIGNE_MONTANT_NUL, "[" + libelleLigne(ligne) + "]"));
                }
                if (!STATUTS_PROGRESSION.contains(nouveauStatutCode)) {
                        return; // D0 → D1 à 0 admis ; les rejets (D3B, D4B) restent possibles
                }
                if (montant == null || montant <= 0) {
                        throw new BusinessException(String.format(ErrorMessages.LIGNE_MONTANT_NUL, "[" + libelleLigne(ligne) + "]"));
                }
        }

        private String libelleLigne(LigneBudgetaire ligne) {
                return ligne.getNomenclature().getCode()
                                + (ligne.getNomActivite() != null ? " – " + ligne.getNomActivite() : "");
        }
}
