package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.budget.enums.ExerciceStatus;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Contrôles uniques portant sur l'exercice budgétaire, réutilisés par les liquidations
 * et le compte de réserve : un exercice clos n'accepte plus de saisie ni d'avancement de dossier.
 */
@Component
public class ExerciceControle {

    /** Refuse l'opération si l'exercice n'est pas ouvert. */
    public void assertOuvert(ExerciceBudgetaire exercice) {
        if (exercice.getStatut() != ExerciceStatus.OUVERT) {
            throw new BusinessException(String.format(ErrorMessages.EXERCICE_CLOS, exercice.getAnnee()));
        }
    }

    /** Date obligatoire (aucun lien avec l'exercice ni le trimestre : l'année budgétaire n'est pas civile). */
    public void assertDateRenseignee(LocalDate date) {
        if (date == null) {
            throw new BusinessException(ErrorMessages.DATE_REQUIRED);
        }
    }
}
