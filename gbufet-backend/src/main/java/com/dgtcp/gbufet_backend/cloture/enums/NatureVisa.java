package com.dgtcp.gbufet_backend.cloture.enums;

/**
 * Périmètre attesté par un visa de clôture.
 * <ul>
 *   <li>BUDGET (CDFM) : plus aucune ligne budgétaire, liquidation ni aménagement en cours.</li>
 *   <li>COMPTE (TGE) : plus aucune opération du compte ni dépassement en attente. Exercice seulement.</li>
 * </ul>
 */
public enum NatureVisa {
    BUDGET,
    COMPTE
}
