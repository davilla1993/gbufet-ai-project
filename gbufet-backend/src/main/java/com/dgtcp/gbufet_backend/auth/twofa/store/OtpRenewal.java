package com.dgtcp.gbufet_backend.auth.twofa.store;

/**
 * Résultat d'une demande de renvoi de code.
 *
 * @param code nouveau code, renseigné seulement pour {@link Outcome#RENEWED}
 */
public record OtpRenewal(Outcome outcome, String username, String code) {

    public enum Outcome {
        RENEWED,
        /** Délai minimum entre deux envois non écoulé ; la session reste ouverte. */
        TOO_SOON,
        /** Nombre maximal de renvois atteint : session fermée. */
        LIMIT_REACHED,
        /** Session inconnue ou expirée. */
        SESSION_CLOSED
    }

    public boolean renewed() {
        return outcome == Outcome.RENEWED;
    }

    static OtpRenewal of(Outcome outcome, String username) {
        return new OtpRenewal(outcome, username, null);
    }

    static OtpRenewal renewed(String username, String code) {
        return new OtpRenewal(Outcome.RENEWED, username, code);
    }
}
