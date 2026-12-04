package com.dgtcp.gbufet_backend.shared.util;

import com.dgtcp.gbufet_backend.shared.exception.BusinessException;

import java.util.List;

/** Bornes de saisie partagées : motifs de rejet, libellés générés et traitements en lot. */
public final class Limites {

    /** Longueur maximale d'un motif de rejet (colonne {@code motif_rejet} des opérations du compte). */
    public static final int MOTIF_MAX = 500;
    /** Longueur maximale du libellé d'une opération du compte. */
    public static final int LIBELLE_OPERATION_MAX = 300;
    /** Nombre maximal de dossiers traités en une seule fois (validation, rejet, approbation en lot). */
    public static final int LOT_MAX = 100;

    private Limites() {
    }

    public static void assertMotifValide(String motif) {
        if (motif != null && motif.trim().length() > MOTIF_MAX) {
            throw new BusinessException(String.format(ErrorMessages.MOTIF_TOO_LONG, MOTIF_MAX));
        }
    }

    public static void assertLotValide(List<?> elements) {
        if (elements != null && elements.size() > LOT_MAX) {
            throw new BusinessException(String.format(ErrorMessages.LOT_TROP_GRAND, LOT_MAX));
        }
    }

    public static String tronquer(String texte, int max) {
        return texte != null && texte.length() > max ? texte.substring(0, max - 1) + "…" : texte;
    }
}
