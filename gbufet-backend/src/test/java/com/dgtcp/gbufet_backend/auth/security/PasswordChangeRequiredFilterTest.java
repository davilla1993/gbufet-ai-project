package com.dgtcp.gbufet_backend.auth.security;

import com.dgtcp.gbufet_backend.shared.security.SecurityErrorWriter;
import com.dgtcp.gbufet_backend.shared.util.ErrorCodes;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordChangeRequiredFilterTest {

    private final PasswordChangeRequiredFilter filter =
            new PasswordChangeRequiredFilter(new SecurityErrorWriter(JsonMapper.builder().build()));

    private static void loginAs(boolean passwordChangeRequired) {
        AppUserDetails user = new AppUserDetails("agent", "x", true, true, passwordChangeRequired, 0, "role", "ROLE", List.of());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    /** Renvoie la chaîne : {@code getRequest()} non nul ⇔ la requête a été transmise. */
    private MockFilterChain run(String method, String uri, MockHttpServletResponse response) throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(new MockHttpServletRequest(method, uri), response, chain);
        return chain;
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void motDePasseProvisoireBloqueLesAutresEndpoints() throws Exception {
        loginAs(true);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = run("GET", "/api/lignes-budgetaires", response);

        assertNull(chain.getRequest());
        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains(ErrorCodes.PASSWORD_CHANGE_REQUIRED));
    }

    @Test
    void motDePasseProvisoireBloqueLeChangementVolontaire() throws Exception {
        loginAs(true);
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertNull(run("PATCH", "/api/auth/change-password", response).getRequest());
        assertEquals(403, response.getStatus());
    }

    @Test
    void motDePasseProvisoireLaissePasserProfilEtDefinition() throws Exception {
        loginAs(true);
        assertNotNull(run("GET", "/api/auth/me", new MockHttpServletResponse()).getRequest());
        assertNotNull(run("POST", "/api/auth/set-password", new MockHttpServletResponse()).getRequest());
    }

    @Test
    void definitionNAcceptePasUneAutreMethode() throws Exception {
        loginAs(true);
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertNull(run("GET", "/api/auth/set-password", response).getRequest());
        assertEquals(403, response.getStatus());
    }

    @Test
    void motDePasseDefinitNeBloqueRien() throws Exception {
        loginAs(false);
        assertNotNull(run("GET", "/api/lignes-budgetaires", new MockHttpServletResponse()).getRequest());
    }

    @Test
    void anonymeLaisseAuxReglesDAutorisation() throws Exception {
        assertNotNull(run("GET", "/api/lignes-budgetaires", new MockHttpServletResponse()).getRequest());
    }
}
