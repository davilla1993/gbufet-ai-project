package com.dgtcp.gbufet_backend.auth.twofa.store;

/**
 * Résultat d'une vérification de code.
 *
 * @param username          titulaire de la session ({@code null} si la session est inconnue)
 * @param remainingAttempts essais restants (pertinent pour {@link Outcome#WRONG_CODE})
 */
public record OtpVerification(Outcome outcome, String username, int remainingAttempts) {

    public enum Outcome {
        SUCCESS,
        /** Code faux, la session reste ouverte. */
        WRONG_CODE,
        /** Code expiré, un renvoi reste possible. */
        CODE_EXPIRED,
        /** Dernier essai épuisé : session fermée. */
        TOO_MANY_ATTEMPTS,
        /** Session inconnue ou expirée. */
        SESSION_CLOSED
    }

    public boolean succeeded() {
        return outcome == Outcome.SUCCESS;
    }

    static OtpVerification of(Outcome outcome, String username) {
        return new OtpVerification(outcome, username, 0);
    }

    static OtpVerification wrongCode(String username, int remainingAttempts) {
        return new OtpVerification(Outcome.WRONG_CODE, username, remainingAttempts);
    }
}
