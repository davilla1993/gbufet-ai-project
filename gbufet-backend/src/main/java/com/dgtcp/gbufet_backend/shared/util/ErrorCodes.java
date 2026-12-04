package com.dgtcp.gbufet_backend.shared.util;

/** Codes machine renvoyés dans {@code ErrorResponse.code} (miroir frontend : {@code error-codes.ts}). */
public final class ErrorCodes {

    public static final String PASSWORD_CHANGE_REQUIRED = "PASSWORD_CHANGE_REQUIRED";
    /** Session de double authentification fermée : il faut se reconnecter. */
    public static final String OTP_SESSION_CLOSED = "OTP_SESSION_CLOSED";

    private ErrorCodes() {
    }
}
