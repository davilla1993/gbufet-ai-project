package com.dgtcp.gbufet_backend.shared.util;

import com.dgtcp.gbufet_backend.shared.exception.BusinessException;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Additions et soustractions de montants (FCFA) sans dépassement silencieux : aucun plafond métier,
 * mais un résultat qui ne tiendrait pas dans un {@code long} est refusé au lieu de donner un solde faux.
 */
public final class CalculMontants {

    private CalculMontants() {
    }

    public static long ajouter(long a, long b) {
        try {
            return Math.addExact(a, b);
        } catch (ArithmeticException e) {
            throw new BusinessException(ErrorMessages.MONTANT_DEPASSE_CAPACITE);
        }
    }

    /**
     * Quantité × prix unitaire, en décimal exact arrondi au franc le plus proche. Une quantité non finie
     * ou un résultat hors d'un {@code long} sont refusés par une erreur métier claire (jamais un 500).
     */
    public static long multiplier(double quantite, long prixUnitaire) {
        try {
            return BigDecimal.valueOf(quantite)
                    .multiply(BigDecimal.valueOf(prixUnitaire))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact();
        } catch (NumberFormatException e) {
            throw new BusinessException(ErrorMessages.QUANTITE_PRIX_INVALIDES);
        } catch (ArithmeticException e) {
            throw new BusinessException(ErrorMessages.LIGNE_MONTANT_TROP_ELEVE);
        }
    }

    public static long retirer(long a, long b) {
        try {
            return Math.subtractExact(a, b);
        } catch (ArithmeticException e) {
            throw new BusinessException(ErrorMessages.MONTANT_DEPASSE_CAPACITE);
        }
    }
}
