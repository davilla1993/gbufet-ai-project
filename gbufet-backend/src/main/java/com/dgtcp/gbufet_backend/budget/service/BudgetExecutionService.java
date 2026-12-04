package com.dgtcp.gbufet_backend.budget.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.security.DirectionScope;
import com.dgtcp.gbufet_backend.shared.util.CalculMontants;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BudgetExecutionService {

    private final LigneBudgetaireRepository ligneRepository;
    private final AuditService auditService;
    private final DirectionScope directionScope;
    private final RowLocker rowLocker;

    public void virementCredit(String sourcePublicId, String ciblePublicId, Long montant) {
        if (montant == null || montant <= 0) {
            throw new BusinessException("Le montant du virement doit être positif");
        }

        LigneBudgetaire source = ligneRepository.findByPublicId(sourcePublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Ligne source introuvable"));
        
        LigneBudgetaire cible = ligneRepository.findByPublicId(ciblePublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Ligne cible introuvable"));
        verrouillerDansLOrdre(source, cible);
        directionScope.assertCanAccess(source.getDirection());
        directionScope.assertCanAccess(cible.getDirection());

        if (!"D4A".equals(source.getStatut().getCode()) || !"D4A".equals(cible.getStatut().getCode())) {
            throw new BusinessException("Les deux lignes doivent être validées (D4A) pour effectuer un virement.");
        }
        AmenagementRegles.verifierVirementCredit(source, cible);

        long totalExecSource = source.getMontantExecute() != null ? source.getMontantExecute() : 0L;
        long disponibleSource = CalculMontants.retirer(source.getMontantPrevisionnel(), totalExecSource);

        if (montant > disponibleSource) {
            throw new BusinessException("Fonds insuffisants sur la ligne source pour effectuer ce virement.");
        }

        source.setMontantPrevisionnel(CalculMontants.retirer(source.getMontantPrevisionnel(), montant));
        cible.setMontantPrevisionnel(CalculMontants.ajouter(cible.getMontantPrevisionnel(), montant));

        ligneRepository.save(source);
        ligneRepository.save(cible);

        String details = String.format(
            "Virement de %d FCFA. SOURCE: [%s] %s (%s) - Nouveau solde: %d. CIBLE: [%s] %s (%s) - Nouveau solde: %d.",
            montant,
            source.getDirection().getCode(), source.getNomenclature().getCode(), source.getNomActivite(), source.getMontantPrevisionnel(),
            cible.getDirection().getCode(), cible.getNomenclature().getCode(), cible.getNomActivite(), cible.getMontantPrevisionnel()
        );

        auditService.logAction(
                "VIREMENT_CREDIT", 
                "BUDGET_LINE", 
                cible.getPublicId(), 
                details, 
                AuditLog.ActionStatus.SUCCESS
        );
    }

    /**
     * Virement intra-ligne : transfert de montant d'un trimestre à un autre
     * sur la même ligne budgétaire (voir {@link AmenagementRegles}).
     * Optionnellement, les quantités peuvent être ajustées.
     */
    public void virementIntraLigne(String sourcePublicId, String ciblePublicId, Long montant,
                                    Double nouvelleQuantiteSource, Double nouvelleQuantiteCible) {
        if (montant == null || montant <= 0) {
            throw new BusinessException("Le montant du virement doit être positif.");
        }
        // Une quantité fournie mais invalide (négative, non finie) est refusée, jamais ignorée
        if (!quantiteValide(nouvelleQuantiteSource) || !quantiteValide(nouvelleQuantiteCible)) {
            throw new BusinessException(ErrorMessages.QUANTITES_VIREMENT_INVALIDES);
        }

        LigneBudgetaire source = ligneRepository.findByPublicId(sourcePublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Ligne source introuvable."));

        LigneBudgetaire cible = ligneRepository.findByPublicId(ciblePublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Ligne cible introuvable."));
        verrouillerDansLOrdre(source, cible);
        directionScope.assertCanAccess(source.getDirection());
        directionScope.assertCanAccess(cible.getDirection());

        // Vérifier que les deux lignes sont validées (D4A)
        if (!"D4A".equals(source.getStatut().getCode()) || !"D4A".equals(cible.getStatut().getCode())) {
            throw new BusinessException("Les deux lignes doivent être validées (D4A) pour effectuer un virement.");
        }
        AmenagementRegles.verifierReaffectation(source, cible);

        // Vérifier fonds suffisants
        long totalExecSource = source.getMontantExecute() != null ? source.getMontantExecute() : 0L;
        long disponibleSource = CalculMontants.retirer(source.getMontantPrevisionnel(), totalExecSource);

        if (montant > disponibleSource) {
            throw new BusinessException("Fonds insuffisants sur le trimestre source pour effectuer ce virement.");
        }

        // Transférer le montant
        source.setMontantPrevisionnel(CalculMontants.retirer(source.getMontantPrevisionnel(), montant));
        cible.setMontantPrevisionnel(CalculMontants.ajouter(cible.getMontantPrevisionnel(), montant));

        // Ajuster les quantités si fournies (valeurs déjà contrôlées en tête de méthode)
        if (nouvelleQuantiteSource != null) {
            source.setQuantite(nouvelleQuantiteSource);
        }
        if (nouvelleQuantiteCible != null) {
            cible.setQuantite(nouvelleQuantiteCible);
        }

        ligneRepository.save(source);
        ligneRepository.save(cible);

        String sourceTriLabel = source.getTrimestres().stream()
                .map(t -> t.getLibelle()).collect(java.util.stream.Collectors.joining(", "));
        String cibleTriLabel = cible.getTrimestres().stream()
                .map(t -> t.getLibelle()).collect(java.util.stream.Collectors.joining(", "));

        String details = String.format(
            "Réaffectation de %d FCFA (même ligne: %s %s). SOURCE: %s - Nouveau solde: %d. CIBLE: %s - Nouveau solde: %d.",
            montant, source.getNomenclature().getCode(), source.getNomActivite(),
            sourceTriLabel, source.getMontantPrevisionnel(),
            cibleTriLabel, cible.getMontantPrevisionnel()
        );

        auditService.logAction(
                "VIREMENT_INTRA_LIGNE",
                "BUDGET_LINE",
                cible.getPublicId(),
                details,
                AuditLog.ActionStatus.SUCCESS
        );
    }

    /** Absente (null) ou positive/nulle et finie. */
    private boolean quantiteValide(Double quantite) {
        return quantite == null || (quantite >= 0 && Double.isFinite(quantite));
    }

    /** Toujours par identifiant croissant : deux virements croisés (A→B et B→A) ne peuvent pas s'interbloquer. */
    private void verrouillerDansLOrdre(LigneBudgetaire a, LigneBudgetaire b) {
        boolean aDAbord = a.getId() <= b.getId();
        rowLocker.lock(aDAbord ? a : b);
        rowLocker.lock(aDAbord ? b : a);
    }
}
