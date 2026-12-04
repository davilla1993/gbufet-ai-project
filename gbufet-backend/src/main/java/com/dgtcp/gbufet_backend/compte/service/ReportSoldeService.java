package com.dgtcp.gbufet_backend.compte.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.compte.model.CompteReserve;
import com.dgtcp.gbufet_backend.compte.model.OperationCompte;
import com.dgtcp.gbufet_backend.compte.model.TypeOperation;
import com.dgtcp.gbufet_backend.compte.repository.CompteReserveRepository;
import com.dgtcp.gbufet_backend.compte.repository.OperationCompteRepository;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.dgtcp.gbufet_backend.shared.util.CalculMontants;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Report annuel du solde du compte de réserve : à la clôture d'un exercice, son solde devient
 * le solde d'ouverture du nouvel exercice, justifié par une opération système dans le relevé.
 * L'ancien compte garde son solde tel quel, comme historique.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ReportSoldeService {

    private final CompteReserveRepository compteRepository;
    private final OperationCompteRepository operationRepository;
    private final AuditService auditService;
    private final RowLocker rowLocker;

    /** Reporte une seule fois le solde de l'ancien exercice sur le nouveau ; sans effet si le solde est nul. */
    public void reporter(ExerciceBudgetaire ancien, ExerciceBudgetaire nouveau) {
        CompteReserve compteAncien = compteRepository.findByExercice_PublicId(ancien.getPublicId()).orElse(null);
        if (compteAncien == null) {
            return;
        }
        long solde = rowLocker.lock(compteAncien).getSolde();
        if (solde == 0L) {
            return;
        }

        CompteReserve compteNouveau = compteRepository.findByExercice_PublicId(nouveau.getPublicId())
                .orElseGet(() -> compteRepository.save(
                        CompteReserve.builder().exercice(nouveau).solde(0L).build()));
        rowLocker.lock(compteNouveau);
        if (operationRepository.existsByCompteReserveAndReportSoldeTrue(compteNouveau)) {
            return;
        }

        // Montant strictement positif en base : crédit si le solde l'est, sinon débit de sa valeur absolue
        TypeOperation type = solde > 0 ? TypeOperation.CREDIT : TypeOperation.DEBIT;
        long montant = solde > 0 ? solde : Math.negateExact(solde);
        long soldeAvant = compteNouveau.getSolde();
        long soldeApres = CalculMontants.ajouter(soldeAvant, solde);

        compteNouveau.setSolde(soldeApres);
        compteRepository.save(compteNouveau);

        OperationCompte op = operationRepository.save(OperationCompte.builder()
                .compteReserve(compteNouveau)
                .typeOperation(type)
                .montant(montant)
                .libelle("Report du solde de l'exercice " + ancien.getAnnee())
                .dateOperation(LocalDate.now())
                .soldeAvant(soldeAvant)
                .soldeApres(soldeApres)
                .statutCode("FR3A") // validé d'office, hors circuit de validation
                .dateComptabilisation(Instant.now())
                .reportSolde(true)
                .build());

        auditService.logAction("REPORT_SOLDE", "COMPTE_RESERVE", op.getPublicId(),
                "Report du solde de l'exercice " + ancien.getAnnee() + " (" + solde + " FCFA) sur l'exercice "
                        + nouveau.getAnnee(), AuditLog.ActionStatus.SUCCESS);
    }
}
