package com.dgtcp.gbufet_backend.shared.util;

/** Mise en forme des montants dans les messages destinés aux utilisateurs. */
public final class Montants {

    /** Espace insécable : le montant ne se coupe jamais en fin de ligne. */
    private static final char SEPARATEUR = ' ';

    private Montants() {
    }

    /** 40000000 → « 40 000 000 », -1500 → « -1 500 ». */
    public static String format(long montant) {
        String chiffres = Long.toString(Math.abs(montant));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < chiffres.length(); i++) {
            if (i > 0 && (chiffres.length() - i) % 3 == 0) sb.append(SEPARATEUR);
            sb.append(chiffres.charAt(i));
        }
        return montant < 0 ? "-" + sb : sb.toString();
    }
}
