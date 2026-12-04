package com.dgtcp.gbufet_backend.auth.twofa.store;

import com.dgtcp.gbufet_backend.auth.twofa.config.OtpProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Sessions OTP en mémoire, indexées par {@code tempToken}.
 * Chaque mise à jour passe par {@code compute*} : les compteurs restent exacts sous requêtes concurrentes.
 */
@Component
@RequiredArgsConstructor
public class OtpStore {

    private static final SecureRandom RNG = new SecureRandom();

    private final OtpProperties properties;
    private final Clock         clock;

    private final ConcurrentHashMap<String, OtpSession> sessions = new ConcurrentHashMap<>();

    public record OtpCreation(String tempToken, String code) {}

    public OtpCreation create(String username) {
        Instant now       = clock.instant();
        String  code      = generateCode();
        String  tempToken = UUID.randomUUID().toString();
        // Une seule session ouverte par compte : une nouvelle connexion ferme les précédentes.
        closeSessionsOf(username);
        sessions.put(tempToken, new OtpSession(username, code, codeExpiry(now),
                now.plus(Duration.ofMinutes(properties.sessionTtlMinutes())), now, 0, 0));
        return new OtpCreation(tempToken, code);
    }

    /** Ferme toutes les sessions OTP du compte (nouvelle connexion, verrouillage). */
    public void closeSessionsOf(String username) {
        sessions.values().removeIf(session -> session.username().equals(username));
    }

    public OtpVerification verify(String tempToken, String code) {
        AtomicReference<OtpVerification> result =
                new AtomicReference<>(OtpVerification.of(OtpVerification.Outcome.SESSION_CLOSED, null));
        sessions.computeIfPresent(tempToken, (token, session) -> {
            Instant now = clock.instant();
            if (session.isSessionExpired(now)) {
                result.set(OtpVerification.of(OtpVerification.Outcome.SESSION_CLOSED, session.username()));
                return null;
            }
            if (session.isCodeExpired(now)) {
                result.set(OtpVerification.of(OtpVerification.Outcome.CODE_EXPIRED, session.username()));
                return session;
            }
            if (session.matches(code)) {
                result.set(OtpVerification.of(OtpVerification.Outcome.SUCCESS, session.username()));
                return null;
            }
            OtpSession failed    = session.withFailedAttempt();
            int        remaining = properties.maxAttempts() - failed.failedAttempts();
            if (remaining <= 0) {
                result.set(OtpVerification.of(OtpVerification.Outcome.TOO_MANY_ATTEMPTS, session.username()));
                return null;
            }
            result.set(OtpVerification.wrongCode(session.username(), remaining));
            return failed;
        });
        return result.get();
    }

    public OtpRenewal renew(String tempToken) {
        AtomicReference<OtpRenewal> result =
                new AtomicReference<>(OtpRenewal.of(OtpRenewal.Outcome.SESSION_CLOSED, null));
        sessions.computeIfPresent(tempToken, (token, session) -> {
            Instant now = clock.instant();
            if (session.isSessionExpired(now)) {
                result.set(OtpRenewal.of(OtpRenewal.Outcome.SESSION_CLOSED, session.username()));
                return null;
            }
            if (session.resends() >= properties.maxResends()) {
                result.set(OtpRenewal.of(OtpRenewal.Outcome.LIMIT_REACHED, session.username()));
                return null;
            }
            if (now.isBefore(session.lastSentAt().plusSeconds(properties.resendCooldownSeconds()))) {
                result.set(OtpRenewal.of(OtpRenewal.Outcome.TOO_SOON, session.username()));
                return session;
            }
            String code = generateCode();
            result.set(OtpRenewal.renewed(session.username(), code));
            return session.withNewCode(code, codeExpiry(now), now);
        });
        return result.get();
    }

    /** Sans purge, les sessions abandonnées (onglet fermé) resteraient en mémoire indéfiniment. */
    @Scheduled(fixedDelayString = "PT1M")
    public void purgeExpired() {
        Instant now = clock.instant();
        sessions.values().removeIf(session -> session.isSessionExpired(now));
    }

    int size() {
        return sessions.size();
    }

    private Instant codeExpiry(Instant now) {
        return now.plus(Duration.ofMinutes(properties.ttlMinutes()));
    }

    private String generateCode() {
        return String.format("%06d", RNG.nextInt(1_000_000));
    }
}
