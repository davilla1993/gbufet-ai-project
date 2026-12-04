package com.dgtcp.gbufet_backend.auth.security;
import com.dgtcp.gbufet_backend.auth.protection.AccountLockout;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final AccountLockout accountLockout;
    private final UserProfiles userProfiles;

    /**
     * {@code noRollbackFor} : à la connexion, cette méthode rejoint la transaction de {@code AuthService.login}.
     * Sans lui, un identifiant inconnu marquerait cette transaction « rollback-only » (500 au lieu de 401).
     */
    @Override
    @Transactional(noRollbackFor = UsernameNotFoundException.class)
    public AppUserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = findUser(username);
        return toDetails(user, userProfiles.principal(user));
    }

    /**
     * Compte chargé avec le profil actif du jeton (relu en base à chaque requête : effet immédiat).
     * @throws org.springframework.security.authentication.BadCredentialsException si le compte ne détient plus
     *         ce profil, ou s'il est désactivé ; jamais de repli sur un autre profil.
     */
    @Transactional(readOnly = true)
    public AppUserDetails loadForProfile(String username, String profilePublicId) {
        User user = findUser(username);
        return toDetails(user, userProfiles.requireHeld(user, profilePublicId));
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(ErrorMessages.USER_NOT_FOUND));
    }

    private AppUserDetails toDetails(User user, Role profile) {
        List<GrantedAuthority> authorities = userProfiles.permissionsOf(profile).stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());

        return new AppUserDetails(
                user.getUsername(),
                user.getPassword(),
                Boolean.TRUE.equals(user.getActive()),
                !accountLockout.isLocked(user),
                Boolean.TRUE.equals(user.getFirstLogin()),
                user.getTokenVersion(),
                profile.getPublicId(),
                profile.getName().name(),
                authorities
        );
    }
}


