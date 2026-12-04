package com.dgtcp.gbufet_backend.auth.protection;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Limitation des tentatives de connexion ({@code app.security.rate-limit.*}).
 *
 * @param loginCapacity        tentatives autorisées par couple (IP, identifiant) sur la fenêtre
 * @param loginDurationMinutes durée de la fenêtre
 */
@ConfigurationProperties(prefix = "app.security.rate-limit")
public record RateLimitProperties(
        int loginCapacity,
        int loginDurationMinutes
) {
}
