package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import java.util.Objects;

/**
 * Contrôle commun des trimestres d'une ligne budgétaire, en création et en modification :
 * même année que l'exercice, et trimestre non clôturé. Aucun lien avec une date
 * (l'année budgétaire ne suit pas le calendrier).
 */
public final class LigneTrimestreRegles {

    private LigneTrimestreRegles() {
    }

    public static void verifier(Trimestre trimestre, ExerciceBudgetaire exercice) {
        if (!Objects.equals(trimestre.getAnnee(), exercice.getAnnee())) {
            throw new BusinessException(ErrorMessages.TRIMESTRE_INVALID);
        }
        if (trimestre.getStatut() == TrimestreStatut.CLOTURE) {
            throw new BusinessException(String.format(ErrorMessages.LIGNE_TRIMESTRE_CLOTURE, trimestre.getLibelle()));
        }
    }
}
