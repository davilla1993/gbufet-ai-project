package com.dgtcp.gbufet_backend.auth.twofa.service;

import com.dgtcp.gbufet_backend.auth.twofa.store.OtpRenewal;
import com.dgtcp.gbufet_backend.auth.twofa.store.OtpVerification;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorCodes;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

/** Traduit les échecs OTP en erreurs API ; {@code OTP_SESSION_CLOSED} renvoie l'utilisateur à la connexion. */
public final class OtpFailures {

    private OtpFailures() {
    }

    /**
     * @param essaisCompte échecs encore possibles avant le verrouillage du compte : le message annonce
     *                     le plus petit des deux décomptes (session de code, compte)
     */
    public static BusinessException toException(OtpVerification verification, int essaisCompte) {
        return switch (verification.outcome()) {
            case WRONG_CODE -> new BusinessException(String.format(ErrorMessages.OTP_CODE_INCORRECT,
                    Math.min(verification.remainingAttempts(), essaisCompte)));
            case CODE_EXPIRED -> new BusinessException(ErrorMessages.OTP_CODE_EXPIRED);
            case TOO_MANY_ATTEMPTS -> sessionClosed(ErrorMessages.OTP_TOO_MANY_ATTEMPTS);
            case SESSION_CLOSED -> sessionClosed(ErrorMessages.OTP_SESSION_EXPIRED);
            case SUCCESS -> throw new IllegalArgumentException("Une vérification réussie n'est pas un échec.");
        };
    }

    public static BusinessException toException(OtpRenewal renewal) {
        return switch (renewal.outcome()) {
            case TOO_SOON -> new BusinessException(ErrorMessages.OTP_RESEND_TOO_SOON);
            case LIMIT_REACHED -> sessionClosed(ErrorMessages.OTP_RESEND_LIMIT);
            case SESSION_CLOSED -> sessionClosed(ErrorMessages.OTP_SESSION_EXPIRED);
            case RENEWED -> throw new IllegalArgumentException("Un renvoi réussi n'est pas un échec.");
        };
    }

    /** Compte verrouillé par des codes erronés : la session est fermée, l'agent revient à la connexion. */
    public static BusinessException accountLocked() {
        return sessionClosed(ErrorMessages.OTP_ACCOUNT_LOCKED);
    }

    private static BusinessException sessionClosed(String message) {
        return new BusinessException(message, ErrorCodes.OTP_SESSION_CLOSED);
    }
}
