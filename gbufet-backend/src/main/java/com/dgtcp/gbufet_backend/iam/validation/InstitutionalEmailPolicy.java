package com.dgtcp.gbufet_backend.iam.validation;

import java.util.regex.Pattern;

/** Règle d'adresse email des comptes : uniquement le domaine du Trésor public. */
public final class InstitutionalEmailPolicy {

    public static final String DOMAIN = "tresorpublic.gouv.tg";

    /** Une partie locale sans « @ » ni espace, puis exactement le domaine (casse indifférente). */
    public static final String REGEX = "^[^@\\s]+@tresorpublic\\.gouv\\.tg$";

    private static final Pattern PATTERN = Pattern.compile(REGEX, Pattern.CASE_INSENSITIVE);

    private InstitutionalEmailPolicy() {
    }

    public static boolean isInstitutional(String email) {
        return email != null && PATTERN.matcher(email).matches();
    }
}
