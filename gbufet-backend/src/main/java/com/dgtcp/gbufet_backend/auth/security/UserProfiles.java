package com.dgtcp.gbufet_backend.auth.security;

import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.model.User;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Profils d'un compte : le rôle principal et, au plus, un rôle additionnel (délégation). Un seul profil
 * est actif à la fois. Seul point de calcul des permissions : le profil actif en est l'unique source.
 */
@Component
public class UserProfiles {

    /** Volontairement muet sur la cause (profil non détenu, retiré, désactivé ou absent du jeton). */
    private static final String INVALID_PROFILE = "Profil actif invalide";

    public Role principal(User user) {
        return user.getRole();
    }

    /** Profils que le compte peut activer aujourd'hui : principal puis additionnel, désactivés exclus. */
    public List<Role> available(User user) {
        List<Role> profiles = new ArrayList<>();
        if (isActive(user.getRole())) {
            profiles.add(user.getRole());
        }
        user.getAdditionalRoles().stream()
                .filter(UserProfiles::isActive)
                .filter(role -> profiles.stream().noneMatch(p -> p.getPublicId().equals(role.getPublicId())))
                .forEach(profiles::add);
        return profiles;
    }

    /**
     * Le profil demandé, à condition que le compte le détienne et qu'il soit actif.
     * Aucun repli sur un autre profil : {@link BadCredentialsException} sinon.
     */
    public Role requireHeld(User user, String profilePublicId) {
        if (profilePublicId == null || profilePublicId.isBlank()) {
            throw new BadCredentialsException(INVALID_PROFILE);
        }
        return available(user).stream()
                .filter(role -> role.getPublicId().equals(profilePublicId))
                .findFirst()
                .orElseThrow(() -> new BadCredentialsException(INVALID_PROFILE));
    }

    /** Permissions du seul profil donné (aucune sinon : un rôle désactivé ne donne rien). */
    public Set<String> permissionsOf(Role profile) {
        Set<String> permissions = new LinkedHashSet<>();
        if (isActive(profile)) {
            profile.getPermissions().forEach(p -> permissions.add(p.getName()));
        }
        return permissions;
    }

    private static boolean isActive(Role role) {
        return role != null && Boolean.TRUE.equals(role.getActive());
    }
}
