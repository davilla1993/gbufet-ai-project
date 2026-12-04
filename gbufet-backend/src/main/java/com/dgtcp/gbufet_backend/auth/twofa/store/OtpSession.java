package com.dgtcp.gbufet_backend.auth.twofa.store;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;

/** État immuable d'une session OTP : chaque évolution produit une nouvelle instance. */
record OtpSession(
        String username,
        String code,
        Instant codeExpiresAt,
        Instant sessionExpiresAt,
        Instant lastSentAt,
        int failedAttempts,
        int resends
) {

    boolean isSessionExpired(Instant now) {
        return now.isAfter(sessionExpiresAt);
    }

    boolean isCodeExpired(Instant now) {
        return now.isAfter(codeExpiresAt);
    }

    /** Comparaison à temps constant : la durée ne révèle pas le nombre de chiffres corrects. */
    boolean matches(String candidate) {
        if (candidate == null) return false;
        return MessageDigest.isEqual(
                code.getBytes(StandardCharsets.UTF_8),
                candidate.getBytes(StandardCharsets.UTF_8));
    }

    OtpSession withFailedAttempt() {
        return new OtpSession(username, code, codeExpiresAt, sessionExpiresAt, lastSentAt,
                failedAttempts + 1, resends);
    }

    OtpSession withNewCode(String newCode, Instant newCodeExpiresAt, Instant sentAt) {
        return new OtpSession(username, newCode, newCodeExpiresAt, sessionExpiresAt, sentAt,
                failedAttempts, resends + 1);
    }
}
