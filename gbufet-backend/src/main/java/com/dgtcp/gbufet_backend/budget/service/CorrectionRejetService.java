package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.dto.LigneBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.enums.ActionLigne;
import com.dgtcp.gbufet_backend.budget.mapper.LigneBudgetaireMapper;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.nomenclature.repository.NomenclatureRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.security.DirectionScope;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Correction d'une ligne budgétaire rejetée : crée la ligne corrigée (D1) liée à la ligne d'origine.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CorrectionRejetService {

        private final LigneBudgetaireRepository repository;
        private final NomenclatureRepository nomenclatureRepository;
        private final LigneBudgetaireMapper mapper;
        private final AuditService auditService;
        private final DirectionScope directionScope;
        private final RowLocker rowLocker;
        private final ExerciceControle exerciceControle;
        private final LigneHistoriqueService historique;
        private final LigneSaisieRegles saisieRegles;

        /**
         * Correction d'une ligne rejetée (D3B, D4B) : nouvelle ligne au statut D1, avec les valeurs saisies,
         * dans la même direction et le même exercice, liée à la ligne d'origine. La ligne rejetée garde son
         * statut et son motif ; elle ne se corrige qu'une fois (verrou sur elle, contrainte d'unicité en base).
         */
        @Transactional
        public LigneBudgetaireDTO corrigerRejet(String publicId, LigneBudgetaireDTO dto) {
                LigneBudgetaire origine = rowLocker.lock(repository.findByPublicId(publicId)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND)));
                directionScope.assertCanAccess(origine.getDirection());
                String statutOrigine = origine.getStatut().getCode();
                assertCorrigeable(origine);

                Nomenclature nom = nomenclatureRepository.findByPublicId(dto.getNomenclature().getPublicId())
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
                saisieRegles.assertNomenclatureImputable(nom);

                // Même contrôle d'exercice que la création (verrou contre une clôture simultanée)
                ExerciceBudgetaire ex = origine.getExercice();
                exerciceControle.assertOuvert(rowLocker.lock(ex));
                saisieRegles.assertSaisieOuverte(ex);

                LigneBudgetaire correction = saisieRegles.construireLigne(dto, nom, origine.getDirection(), ex,
                                saisieRegles.statutInitial());
                correction.setLigneOrigine(origine);

                LigneBudgetaire saved = repository.save(correction);
                historique.enregistrer(origine, ActionLigne.CORRIGEE, statutOrigine, null);
                historique.enregistrer(saved, ActionLigne.CORRECTION, null, null);
                auditService.logAction("CORRECTION_REJET", "LIGNE_BUDGETAIRE", saved.getPublicId(),
                                "Correction de la ligne rejetée " + origine.getPublicId() + " (" + statutOrigine + ")"
                                                + " | Montant : " + LigneSaisieRegles.montantOuZero(origine.getMontantPrevisionnel())
                                                + " -> " + saved.getMontantPrevisionnel() + " FCFA",
                                AuditLog.ActionStatus.SUCCESS);
                LigneBudgetaireDTO resultat = mapper.toDto(saved);
                resultat.setLigneOriginePublicId(origine.getPublicId());
                return resultat;
        }

        /** Une ligne ne se corrige que si elle est rejetée (D3B, D4B) et pas déjà corrigée. */
        private void assertCorrigeable(LigneBudgetaire origine) {
                if (!LigneSaisieRegles.STATUTS_REJET.contains(origine.getStatut().getCode())) {
                        throw new BusinessException(ErrorMessages.LIGNE_NON_REJETEE);
                }
                if (repository.existsByLigneOrigine(origine)) {
                        throw new BusinessException(ErrorMessages.LIGNE_DEJA_CORRIGEE);
                }
        }
}
