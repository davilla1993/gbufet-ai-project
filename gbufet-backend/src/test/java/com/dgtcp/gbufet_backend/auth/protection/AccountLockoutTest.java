package com.dgtcp.gbufet_backend.auth.protection;

import com.dgtcp.gbufet_backend.iam.model.User;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountLockoutTest {

    /** 3 échecs, verrou de 15 min. */
    private final MutableClock   clock   = new MutableClock();
    private final AccountLockout lockout = new AccountLockout(new LockoutProperties(3, 15), clock);
    private final User           user    = User.builder().build();

    @Test
    void verrouilleAuTroisiemeEchec() {
        assertFalse(lockout.recordFailure(user));
        assertFalse(lockout.recordFailure(user));
        assertFalse(lockout.isLocked(user));

        assertTrue(lockout.recordFailure(user));
        assertTrue(lockout.isLocked(user));
    }

    @Test
    void deverrouilleApresLaDureeAvecTousLesEssais() {
        for (int i = 0; i < 3; i++) lockout.recordFailure(user);
        clock.advance(Duration.ofMinutes(15));

        assertFalse(lockout.isLocked(user));
        assertFalse(lockout.recordFailure(user));
        assertFalse(lockout.recordFailure(user));
    }

    @Test
    void connexionReussieRemetLeCompteurAZero() {
        lockout.recordFailure(user);
        lockout.recordFailure(user);
        lockout.recordSuccess(user);

        assertEquals(0, user.getFailedLoginAttempts());
        assertFalse(lockout.recordFailure(user));
    }

    @Test
    void deverrouillageParLAdminAvantLExpiration() {
        for (int i = 0; i < 3; i++) lockout.recordFailure(user);
        lockout.unlock(user);

        assertFalse(lockout.isLocked(user));
        assertFalse(lockout.recordFailure(user));
    }

    @Test
    void compteurAbsentEnBaseTraiteCommeZero() {
        user.setFailedLoginAttempts(null);
        assertFalse(lockout.recordFailure(user));
        assertEquals(1, user.getFailedLoginAttempts());
    }
}
