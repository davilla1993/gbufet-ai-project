package com.dgtcp.gbufet_backend.shared.util;

import java.util.Locale;

/** Prépare un texte saisi pour un filtre LIKE : %, _ et le caractère d'échappement sont cherchés tels quels. */
public final class LikeEscaper {

    /** À passer en troisième argument de {@code cb.like(...)}. */
    public static final char ESCAPE = '\\';

    private LikeEscaper() {}

    /** Motif « contient » en minuscules : {@code %texte%}, caractères spéciaux échappés. */
    public static String contains(String text) {
        String escaped = text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
