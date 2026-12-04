package com.dgtcp.gbufet_backend.auth.validation;

/**
 * Règle de mot de passe, définie en un seul endroit (miroir frontend : {@code password-policy.ts}).
 * Longueur maximale choisie pour le projet, et sous la limite de 72 octets de BCrypt.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 25;

    public static final String REGEX =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{" + MIN_LENGTH + "," + MAX_LENGTH + "}$";

    private PasswordPolicy() {
    }
}
