package com.dgtcp.gbufet_backend.shared.security;

import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.organisation.model.Direction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DirectionScopeTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final DirectionScope scope = new DirectionScope(userRepository);

    private static Direction direction(String publicId) {
        Direction d = new Direction();
        d.setPublicId(publicId);
        return d;
    }

    private void loginAs(String username, Direction userDirection, String... authorities) {
        User user = new User();
        user.setUsername(username);
        user.setDirection(userDirection);
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                username, null, Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList()));
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void utilisateurDirectionEstForceSurSaDirection() {
        loginAs("ud", direction("DIR-A"), "ligne:read");
        assertEquals("DIR-A", scope.resolveFilter(null));      // pas de filtre → pas « toutes »
        assertEquals("DIR-A", scope.resolveFilter("DIR-B"));   // filtre d'une autre direction ignoré
    }

    @Test
    void utilisateurDirectionNePeutPasToucherUneAutreDirection() {
        loginAs("ud", direction("DIR-A"), "ligne:write");
        assertDoesNotThrow(() -> scope.assertCanAccess(direction("DIR-A")));
        assertThrows(AccessDeniedException.class, () -> scope.assertCanAccess(direction("DIR-B")));
        assertThrows(AccessDeniedException.class, () -> scope.assertCanAccess(null));
    }

    @Test
    void utilisateurGlobalConserveSonFiltre() {
        loginAs("cdfm", direction("DAM"), "ligne:read", DirectionScope.ALL_DIRECTIONS);
        assertNull(scope.resolveFilter(null));
        assertEquals("DIR-B", scope.resolveFilter("DIR-B"));
        assertDoesNotThrow(() -> scope.assertCanAccess(direction("DIR-B")));
    }

    @Test
    void utilisateurSansDirectionNiPerimetreGlobalNeVoitRien() {
        loginAs("orphelin", null, "ligne:read");
        assertThrows(AccessDeniedException.class, () -> scope.resolveFilter(null));
    }
}
