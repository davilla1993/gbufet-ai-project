package com.dgtcp.gbufet_backend.auth.twofa.store;

import com.dgtcp.gbufet_backend.auth.twofa.config.OtpProperties;
import com.dgtcp.gbufet_backend.auth.twofa.store.OtpVerification.Outcome;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OtpStoreTest {

    /** ttl 5 min, session 20 min, 5 essais, 3 renvois, 60 s entre deux envois. */
    private static final OtpProperties PROPS = new OtpProperties(5, 20, 5, 3, 60);

    private final MutableClock clock = new MutableClock();
    private final OtpStore     store = new OtpStore(PROPS, clock);

    private static String wrong(String code) {
        return code.equals("000000") ? "111111" : "000000";
    }

    @Test
    void bonCodeAcceptePuisSessionConsommee() {
        OtpStore.OtpCreation otp = store.create("agent");

        OtpVerification ok = store.verify(otp.tempToken(), otp.code());
        assertEquals(Outcome.SUCCESS, ok.outcome());
        assertEquals("agent", ok.username());

        assertEquals(Outcome.SESSION_CLOSED, store.verify(otp.tempToken(), otp.code()).outcome());
    }

    @Test
    void codeFauxDecompteLesEssaisRestants() {
        OtpStore.OtpCreation otp = store.create("agent");

        OtpVerification first = store.verify(otp.tempToken(), wrong(otp.code()));
        assertEquals(Outcome.WRONG_CODE, first.outcome());
        assertEquals(4, first.remainingAttempts());

        assertEquals(3, store.verify(otp.tempToken(), wrong(otp.code())).remainingAttempts());
    }

    @Test
    void cinquiemeEchecFermeLaSessionMemeAvecLeBonCodeEnsuite() {
        OtpStore.OtpCreation otp = store.create("agent");
        for (int i = 0; i < 4; i++) store.verify(otp.tempToken(), wrong(otp.code()));

        assertEquals(Outcome.TOO_MANY_ATTEMPTS, store.verify(otp.tempToken(), wrong(otp.code())).outcome());
        assertEquals(Outcome.SESSION_CLOSED, store.verify(otp.tempToken(), otp.code()).outcome());
    }

    @Test
    void lesEssaisSeCumulentAuFilDesRenvois() {
        OtpStore.OtpCreation otp = store.create("agent");
        for (int i = 0; i < 4; i++) store.verify(otp.tempToken(), wrong(otp.code()));

        clock.advance(Duration.ofSeconds(61));
        String code = store.renew(otp.tempToken()).code();

        assertEquals(Outcome.TOO_MANY_ATTEMPTS, store.verify(otp.tempToken(), wrong(code)).outcome());
    }

    @Test
    void codeExpireNeFermePasLaSessionEtLeRenvoiFonctionne() {
        OtpStore.OtpCreation otp = store.create("agent");
        clock.advance(Duration.ofMinutes(6));

        assertEquals(Outcome.CODE_EXPIRED, store.verify(otp.tempToken(), otp.code()).outcome());

        OtpRenewal renewal = store.renew(otp.tempToken());
        assertTrue(renewal.renewed());
        assertEquals(Outcome.SUCCESS, store.verify(otp.tempToken(), renewal.code()).outcome());
    }

    @Test
    void lAncienCodeNEstPlusValideApresRenvoi() {
        OtpStore.OtpCreation otp = store.create("agent");
        clock.advance(Duration.ofSeconds(61));
        String nouveau = store.renew(otp.tempToken()).code();

        if (!nouveau.equals(otp.code())) {
            assertEquals(Outcome.WRONG_CODE, store.verify(otp.tempToken(), otp.code()).outcome());
        }
        assertEquals(Outcome.SUCCESS, store.verify(otp.tempToken(), nouveau).outcome());
    }

    @Test
    void renvoiTropRapprocheRefuseSansFermerLaSession() {
        OtpStore.OtpCreation otp = store.create("agent");
        clock.advance(Duration.ofSeconds(30));

        assertEquals(OtpRenewal.Outcome.TOO_SOON, store.renew(otp.tempToken()).outcome());
        assertEquals(Outcome.SUCCESS, store.verify(otp.tempToken(), otp.code()).outcome());
    }

    @Test
    void quatriemeRenvoiFermeLaSession() {
        OtpStore.OtpCreation otp = store.create("agent");
        for (int i = 0; i < 3; i++) {
            clock.advance(Duration.ofSeconds(61));
            assertTrue(store.renew(otp.tempToken()).renewed());
        }
        clock.advance(Duration.ofSeconds(61));

        assertEquals(OtpRenewal.Outcome.LIMIT_REACHED, store.renew(otp.tempToken()).outcome());
        assertEquals(OtpRenewal.Outcome.SESSION_CLOSED, store.renew(otp.tempToken()).outcome());
    }

    @Test
    void sessionExpireeRefuseeEnVerificationCommeEnRenvoi() {
        OtpStore.OtpCreation otp = store.create("agent");
        clock.advance(Duration.ofMinutes(21));

        assertEquals(OtpRenewal.Outcome.SESSION_CLOSED, store.renew(otp.tempToken()).outcome());
        assertEquals(Outcome.SESSION_CLOSED, store.verify(otp.tempToken(), otp.code()).outcome());
    }

    @Test
    void tokenInconnuOuCodeNulRefuses() {
        assertEquals(Outcome.SESSION_CLOSED, store.verify("inconnu", "123456").outcome());
        assertEquals(OtpRenewal.Outcome.SESSION_CLOSED, store.renew("inconnu").outcome());

        OtpStore.OtpCreation otp = store.create("agent");
        assertEquals(Outcome.WRONG_CODE, store.verify(otp.tempToken(), null).outcome());
    }

    @Test
    void purgeRetireSeulementLesSessionsExpirees() {
        store.create("ancien");
        clock.advance(Duration.ofMinutes(15));
        store.create("recent");
        clock.advance(Duration.ofMinutes(6));

        store.purgeExpired();

        assertEquals(1, store.size());
    }

    @Test
    void chaqueSessionASonPropreToken() {
        assertNotEquals(store.create("agent").tempToken(), store.create("agent").tempToken());
    }

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-10-21T08:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override public Instant instant()              { return now; }
        @Override public ZoneId getZone()               { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone)    { return this; }
    }
}
