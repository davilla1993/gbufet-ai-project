package com.dgtcp.gbufet_backend.auth.protection;

import com.dgtcp.gbufet_backend.iam.model.User;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

/**
 * Verrouillage temporaire après des échecs de mot de passe consécutifs. Le verrou ne bloque que
 * les nouvelles connexions : une session déjà ouverte n'est pas coupée (sinon un tiers pourrait
 * déconnecter un agent en tapant de faux mots de passe sur son identifiant).
 *
 * <p>Modifie l'entité gérée ; la persistance revient à la transaction de l'appelant.
 */
@Component
public class AccountLockout {

    private final LockoutProperties properties;
    private final Clock clock;

    public AccountLockout(LockoutProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public boolean isLocked(User user) {
        return user.getLockedUntil() != null && user.getLockedUntil().isAfter(clock.instant());
    }

    /** @return {@code true} si cet échec déclenche le verrouillage */
    public boolean recordFailure(User user) {
        int attempts = (user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts()) + 1;
        if (attempts < properties.maxFailedAttempts()) {
            user.setFailedLoginAttempts(attempts);
            return false;
        }
        // Compteur remis à zéro : à l'expiration du verrou, l'agent repart avec tous ses essais.
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(clock.instant().plus(Duration.ofMinutes(properties.durationMinutes())));
        return true;
    }

    /** Échecs encore possibles avant le verrouillage (mots de passe et codes partagent ce compteur). */
    public int remainingAttempts(User user) {
        int attempts = user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts();
        return Math.max(0, properties.maxFailedAttempts() - attempts);
    }

    public void recordSuccess(User user) {
        reset(user);
    }

    /** Déverrouillage par l'administrateur, avant l'expiration du verrou. */
    public void unlock(User user) {
        reset(user);
    }

    private void reset(User user) {
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
    }
}
