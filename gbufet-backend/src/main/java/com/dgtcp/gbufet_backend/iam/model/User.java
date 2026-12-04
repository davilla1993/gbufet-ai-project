package com.dgtcp.gbufet_backend.iam.model;
import com.dgtcp.gbufet_backend.organisation.model.Direction;
import com.dgtcp.gbufet_backend.organisation.model.Poste;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity {

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, unique = true, length = 50)
    private String matricule;

    @Column(nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, length = 150)
    private String firstName;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(length = 20)
    private String phoneNumber;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "poste_id", nullable = false)
    private Poste poste;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "direction_id", nullable = false)
    private Direction direction;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    /** Rôles additionnels accordés à cet utilisateur (ex: OD qui reçoit la délégation OP) */
    @Builder.Default
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "user_additional_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> additionalRoles = new HashSet<>();

    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;

    @Builder.Default
    @Column
    private Boolean firstLogin = false;

    /**
     * Fin de validité du mot de passe provisoire généré par l'application ;
     * {@code null} = pas d'expiration (comptes créés par les scripts, ou mot de passe déjà défini par l'agent).
     */
    private Instant temporaryPasswordExpiresAt;

    /** Mots de passe incorrects consécutifs ; remis à zéro à la connexion réussie ou au verrouillage. */
    @Builder.Default
    @Column(nullable = false, columnDefinition = "integer default 0")
    private Integer failedLoginAttempts = 0;

    /** Fin du verrouillage temporaire ; {@code null} = compte non verrouillé. */
    private Instant lockedUntil;

    /** Version des jetons de connexion : un jeton émis avec une autre version est refusé. */
    @Builder.Default
    @Column(nullable = false, columnDefinition = "integer default 0")
    private Integer tokenVersion = 0;

    /** Durée de validité d'un mot de passe provisoire généré par l'application. */
    public static final java.time.Duration TEMPORARY_PASSWORD_VALIDITY = java.time.Duration.ofHours(24);

    /** Démarre la validité (24 h) d'un mot de passe provisoire qui vient d'être généré. */
    public void startTemporaryPasswordValidity() {
        temporaryPasswordExpiresAt = Instant.now().plus(TEMPORARY_PASSWORD_VALIDITY);
    }

    /** Le mot de passe est définitif (ou sans échéance) : plus d'expiration. */
    public void clearTemporaryPasswordValidity() {
        temporaryPasswordExpiresAt = null;
    }

    public boolean isTemporaryPasswordExpired() {
        return temporaryPasswordExpiresAt != null && Instant.now().isAfter(temporaryPasswordExpiresAt);
    }

    /** Met fin à toutes les sessions ouvertes (jetons déjà émis) de cet utilisateur. */
    public void revokeSessions() {
        tokenVersion = tokenVersion + 1;
    }
}


