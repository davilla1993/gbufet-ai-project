package com.dgtcp.gbufet_backend.auth.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

/**
 * Principal applicatif : état du compte lu en base à chaque requête (jamais depuis le JWT),
 * dont l'obligation de remplacer le mot de passe provisoire et la version des jetons valides.
 */
@Getter
public class AppUserDetails extends User {

    private final boolean passwordChangeRequired;
    private final int tokenVersion;
    /** publicId du rôle actif : celui dont les permissions sont les authorities. */
    private final String activeRoleId;
    /** Nom du rôle actif (RoleName), inscrit au journal d'audit avec chaque action. */
    private final String activeRoleName;

    public AppUserDetails(String username, String password, boolean enabled, boolean accountNonLocked,
                          boolean passwordChangeRequired, int tokenVersion, String activeRoleId, String activeRoleName,
                          Collection<? extends GrantedAuthority> authorities) {
        super(username, password, enabled, true, true, accountNonLocked, authorities);
        this.passwordChangeRequired = passwordChangeRequired;
        this.tokenVersion = tokenVersion;
        this.activeRoleId = activeRoleId;
        this.activeRoleName = activeRoleName;
    }
}
