package com.dgtcp.gbufet_backend.cloture.service;

import com.dgtcp.gbufet_backend.budget.enums.StatutAmenagement;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.AmenagementBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.cloture.dto.DossiersEnCours;
import com.dgtcp.gbufet_backend.compte.repository.OperationCompteRepository;
import com.dgtcp.gbufet_backend.liquidation.repository.LiquidationRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Compte les dossiers encore en cours sur un trimestre ou un exercice. Source unique de la règle
 * « tout doit être vidé avant un visa ou une clôture ».
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DossiersEnCoursService {

    // Un dossier est « en cours » tant que son statut n'est pas terminal : un statut ajouté plus tard compte
    // comme en cours tant qu'il n'est pas déclaré ici, et bloque la clôture au lieu de passer inaperçu.

    /**
     * Ligne budgétaire qui ne bloque pas : adoptée (D4A), rejetée (D3B, D4B) ou brouillon d'une direction (D0).
     * Un brouillon non soumis à temps reste à la charge de sa direction et n'empêche aucune clôture.
     */
    public static final List<String> LIGNES_NON_BLOQUANTES = List.of("D0", "D3B", "D4A", "D4B");
    /** Dépassement du solde en attente de l'autorisation du TGE. */
    public static final List<String> DEPASSEMENTS_EN_ATTENTE = List.of("C4T");
    /** Liquidation terminée (approuvée, rejetée, dépassement refusé) ; C4T est compté à part, comme dépassement. */
    public static final List<String> LIQUIDATIONS_HORS_EN_COURS = List.of("C3B", "C4A", "C4B", "C4R", "C4T");
    /** Opération du compte terminée : validée ou rejetée. */
    public static final List<String> OPERATIONS_TERMINEES = List.of("FR3A", "FR3B");

    private final LigneBudgetaireRepository ligneRepository;
    private final LiquidationRepository liquidationRepository;
    private final AmenagementBudgetaireRepository amenagementRepository;
    private final OperationCompteRepository operationRepository;

    /** Dossiers du trimestre ; le compte Fonds d'Équipement, géré à l'année, n'est pas concerné. */
    public DossiersEnCours pourTrimestre(Trimestre trimestre) {
        Integer numero = trimestre.numero();
        if (numero == null) {
            throw new BusinessException(String.format(ErrorMessages.TRIMESTRE_SANS_NUMERO, trimestre.getLibelle()));
        }
        return new DossiersEnCours(
                ligneRepository.countByTrimestreHorsStatuts(trimestre, LIGNES_NON_BLOQUANTES),
                liquidationRepository.countByTrimestreHorsStatuts(numero, trimestre.getAnnee(), LIQUIDATIONS_HORS_EN_COURS),
                liquidationRepository.countByTrimestreAndStatuts(numero, trimestre.getAnnee(), DEPASSEMENTS_EN_ATTENTE),
                amenagementRepository.countByTrimestreAndStatut(trimestre, StatutAmenagement.EN_ATTENTE_OD),
                0);
    }

    public DossiersEnCours pourExercice(ExerciceBudgetaire exercice) {
        return new DossiersEnCours(
                ligneRepository.countByExerciceHorsStatuts(exercice, LIGNES_NON_BLOQUANTES),
                liquidationRepository.countByExerciceHorsStatuts(exercice, LIQUIDATIONS_HORS_EN_COURS),
                liquidationRepository.countByExerciceAndStatuts(exercice, DEPASSEMENTS_EN_ATTENTE),
                amenagementRepository.countByExerciceAndStatut(exercice, StatutAmenagement.EN_ATTENTE_OD),
                operationRepository.countByExerciceHorsStatuts(exercice, OPERATIONS_TERMINEES));
    }
}
