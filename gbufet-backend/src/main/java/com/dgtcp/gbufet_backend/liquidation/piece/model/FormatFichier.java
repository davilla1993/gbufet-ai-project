package com.dgtcp.gbufet_backend.liquidation.piece.model;

import java.util.Arrays;
import java.util.Optional;

/**
 * Formats acceptés pour une pièce justificative, reconnus à leur <b>signature</b> (premiers octets du
 * contenu), jamais à l'extension ni au type annoncé par le navigateur, que l'utilisateur maîtrise.
 */
public enum FormatFichier {
    PDF("application/pdf", "pdf", new byte[] {'%', 'P', 'D', 'F', '-'}),
    PNG("image/png", "png", new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}),
    JPEG("image/jpeg", "jpg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});

    /** Octets à lire pour reconnaître n'importe quel format de la liste. */
    public static final int TAILLE_SIGNATURE_MAX = 8;

    private final String typeMime;
    private final String extension;
    private final byte[] signature;

    FormatFichier(String typeMime, String extension, byte[] signature) {
        this.typeMime = typeMime;
        this.extension = extension;
        this.signature = signature;
    }

    public String getTypeMime() {
        return typeMime;
    }

    public String getExtension() {
        return extension;
    }

    /** Format dont la signature ouvre l'entête donné ; vide si aucun format accepté ne correspond. */
    public static Optional<FormatFichier> reconnaitre(byte[] entete) {
        return Arrays.stream(values()).filter(f -> f.commencePar(entete)).findFirst();
    }

    private boolean commencePar(byte[] entete) {
        if (entete == null || entete.length < signature.length) return false;
        for (int i = 0; i < signature.length; i++) {
            if (entete[i] != signature[i]) return false;
        }
        return true;
    }
}
