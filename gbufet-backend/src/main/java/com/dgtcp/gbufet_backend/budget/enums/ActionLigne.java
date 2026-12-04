package com.dgtcp.gbufet_backend.budget.enums;

import lombok.Getter;

/** Action inscrite à l'historique d'une ligne budgétaire (élaboration, D0 → D4A et rejets). */
@Getter
public enum ActionLigne {

    CREATION("Création"),
    MODIFICATION("Modification"),
    SOUMISSION("Soumission pour étude"),
    TRANSMISSION("Transmission à l'OD"),
    VISA("Visa"),
    ADOPTION("Adoption"),
    REJET_OD("Rejet au visa"),
    REJET_OP("Rejet à l'adoption"),
    /** Inscrite sur la ligne rejetée au moment de sa correction. */
    CORRIGEE("Corrigée"),
    /** Première action de la ligne qui corrige une ligne rejetée. */
    CORRECTION("Correction d'une ligne rejetée");

    private final String libelle;

    ActionLigne(String libelle) {
        this.libelle = libelle;
    }

    /** Action correspondant à un changement de statut du circuit C1. */
    public static ActionLigne depuisTransition(String statutAvant, String statutApres) {
        return switch (statutApres) {
            case "D1" -> SOUMISSION;
            case "D2" -> TRANSMISSION;
            case "D3A" -> VISA;
            case "D3B" -> REJET_OD;
            case "D4A" -> ADOPTION;
            case "D4B" -> REJET_OP;
            default -> throw new IllegalArgumentException("Transition sans action d'historique : "
                    + statutAvant + " -> " + statutApres);
        };
    }
}
