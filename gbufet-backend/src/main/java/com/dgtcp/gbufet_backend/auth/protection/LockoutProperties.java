package com.dgtcp.gbufet_backend.auth.protection;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Verrouillage temporaire de compte ({@code app.security.lockout.*}).
 *
 * @param maxFailedAttempts échecs de mot de passe consécutifs avant verrouillage
 * @param durationMinutes   durée du verrouillage
 */
@ConfigurationProperties(prefix = "app.security.lockout")
public record LockoutProperties(
        int maxFailedAttempts,
        int durationMinutes
) {
}
