package com.dgtcp.gbufet_backend.liquidation.service;

import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.liquidation.repository.LiquidationRepository;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Attribue les références de liquidation ({@code LQ-ANNÉE-SEQ}) à partir d'un compteur porté par
 * l'exercice. Le compteur n'est jamais décrémenté : la référence d'un brouillon supprimé n'est
 * jamais réattribuée.
 *
 * <p>La ligne d'exercice est verrouillée jusqu'à la fin de la transaction appelante. Ce verrou est le
 * seul pris par la création d'une liquidation : aucun risque d'interblocage avec {@code changerStatut}
 * (liquidation, puis ligne budgétaire), qui ne verrouille jamais l'exercice.
 */
@Component
@RequiredArgsConstructor
public class LiquidationReferenceGenerator {

    private static final String PREFIXE = "LQ-";

    private final LiquidationRepository liquidationRepository;
    private final RowLocker rowLocker;

    /** Réserve et retourne la prochaine référence de l'exercice. À appeler dans la transaction de création. */
    public String next(ExerciceBudgetaire exercice) {
        rowLocker.lock(exercice);
        Long dernier = exercice.getDernierNumeroLiquidation();
        if (dernier == null) {
            // Données antérieures au compteur : on reprend au plus grand numéro existant
            dernier = plusGrandNumeroExistant(exercice);
        }
        long numero = dernier + 1;
        exercice.setDernierNumeroLiquidation(numero);
        return PREFIXE + exercice.getAnnee() + "-" + String.format("%04d", numero);
    }

    /** Plus grand numéro des références existantes de l'exercice (0 si aucune), lu dans la référence et non compté. */
    private long plusGrandNumeroExistant(ExerciceBudgetaire exercice) {
        long max = 0L;
        for (String reference : liquidationRepository.findReferencesByExercice(exercice.getPublicId())) {
            if (reference == null) {
                continue;
            }
            try {
                max = Math.max(max, Long.parseLong(reference.substring(reference.lastIndexOf('-') + 1)));
            } catch (NumberFormatException e) {
                // Référence au format inattendu : ignorée
            }
        }
        return max;
    }
}
