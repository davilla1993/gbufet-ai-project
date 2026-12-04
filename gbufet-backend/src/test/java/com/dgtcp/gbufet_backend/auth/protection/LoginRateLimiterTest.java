package com.dgtcp.gbufet_backend.auth.protection;

import com.dgtcp.gbufet_backend.shared.exception.TooManyRequestsException;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginRateLimiterTest {

    /** 3 tentatives par fenêtre de 15 min. */
    private final MutableClock     clock   = new MutableClock();
    private final LoginRateLimiter limiter = new LoginRateLimiter(new RateLimitProperties(3, 15), clock);

    private void consume(String ip, String user, int times) {
        for (int i = 0; i < times; i++) limiter.acquire(ip, user);
    }

    @Test
    void refuseAuDelaDeLaCapacite() {
        consume("10.0.0.1", "agent", 3);
        assertThrows(TooManyRequestsException.class, () -> limiter.acquire("10.0.0.1", "agent"));
    }

    @Test
    void nouvelleFenetreApresLaDuree() {
        consume("10.0.0.1", "agent", 3);
        clock.advance(Duration.ofMinutes(15));
        assertDoesNotThrow(() -> limiter.acquire("10.0.0.1", "agent"));
    }

    @Test
    void autresAgentsDeLaMemeIpNonBloques() {
        consume("10.0.0.1", "agent", 3);
        assertDoesNotThrow(() -> limiter.acquire("10.0.0.1", "collegue"));
    }

    @Test
    void identifiantInsensibleALaCasseEtAuxEspaces() {
        consume("10.0.0.1", "Agent", 3);
        assertThrows(TooManyRequestsException.class, () -> limiter.acquire("10.0.0.1", " agent "));
    }

    @Test
    void liberationDeLIdentifiantSurToutesLesAdresses() {
        consume("10.0.0.1", "agent", 3);
        consume("10.0.0.2", "agent", 3);
        consume("10.0.0.1", "collegue", 3);

        limiter.release(" Agent ");

        assertDoesNotThrow(() -> limiter.acquire("10.0.0.1", "agent"));
        assertDoesNotThrow(() -> limiter.acquire("10.0.0.2", "agent"));
        assertThrows(TooManyRequestsException.class, () -> limiter.acquire("10.0.0.1", "collegue"));
    }

    @Test
    void purgeRetireLesFenetresExpirees() {
        limiter.acquire("10.0.0.1", "ancien");
        clock.advance(Duration.ofMinutes(10));
        limiter.acquire("10.0.0.1", "recent");
        clock.advance(Duration.ofMinutes(6));

        limiter.purgeExpired();

        assertEquals(1, limiter.size());
    }
}
