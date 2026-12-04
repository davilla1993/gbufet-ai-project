package com.dgtcp.gbufet_backend.auth.twofa.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Paramètres de la double authentification ({@code app.security.otp.*}).
 *
 * @param ttlMinutes            durée de validité d'un code
 * @param sessionTtlMinutes     durée de vie de la session OTP (code initial + renvois)
 * @param maxAttempts           essais incorrects tolérés par session, tous codes confondus
 * @param maxResends            renvois autorisés par session
 * @param resendCooldownSeconds délai minimum entre deux envois
 */
@ConfigurationProperties(prefix = "app.security.otp")
public record OtpProperties(
        int ttlMinutes,
        int sessionTtlMinutes,
        int maxAttempts,
        int maxResends,
        int resendCooldownSeconds
) {
}
