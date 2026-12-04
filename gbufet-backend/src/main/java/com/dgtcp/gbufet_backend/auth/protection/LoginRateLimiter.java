package com.dgtcp.gbufet_backend.auth.protection;

import com.dgtcp.gbufet_backend.shared.exception.TooManyRequestsException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fenêtre fixe par couple (IP, identifiant) : au-delà de la capacité, la connexion est refusée (429)
 * jusqu'à la fin de la fenêtre, que les tentatives aient réussi ou non.
 *
 * <p>Clé IP + identifiant et non IP seule : les agents d'un même bâtiment sortent par la même adresse.
 * L'IP est celle résolue par Tomcat : un {@code X-Forwarded-For} n'est retenu que venant d'un proxy de confiance.
 *
 * <p>{@link #release} libère un identifiant sur toutes les adresses (déverrouillage par l'administrateur).
 */
@Component
public class LoginRateLimiter {

    private record Window(Instant start, int count) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final RateLimitProperties properties;
    private final Clock clock;

    public LoginRateLimiter(RateLimitProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    /** @throws TooManyRequestsException si la capacité de la fenêtre est dépassée */
    public void acquire(String clientIp, String username) {
        Instant now = clock.instant();
        Window window = windows.compute(key(clientIp, username), (k, current) ->
                current == null || isExpired(current, now)
                        ? new Window(now, 1)
                        : new Window(current.start(), current.count() + 1));

        if (window.count() > properties.loginCapacity()) {
            throw new TooManyRequestsException(ErrorMessages.LOGIN_RATE_LIMITED);
        }
    }

    public void release(String username) {
        String suffix = "|" + normalize(username);
        windows.keySet().removeIf(key -> key.endsWith(suffix));
    }

    @Scheduled(fixedDelayString = "PT5M")
    void purgeExpired() {
        Instant now = clock.instant();
        windows.values().removeIf(window -> isExpired(window, now));
    }

    int size() {
        return windows.size();
    }

    private boolean isExpired(Window window, Instant now) {
        return !now.isBefore(window.start().plus(Duration.ofMinutes(properties.loginDurationMinutes())));
    }

    private static String key(String clientIp, String username) {
        return clientIp + "|" + normalize(username);
    }

    private static String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
