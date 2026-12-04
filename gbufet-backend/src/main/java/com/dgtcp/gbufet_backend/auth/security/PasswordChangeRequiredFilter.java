package com.dgtcp.gbufet_backend.auth.security;

import com.dgtcp.gbufet_backend.shared.security.SecurityErrorWriter;
import com.dgtcp.gbufet_backend.shared.util.ErrorCodes;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

import static org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher.pathPattern;

/**
 * Tant que le mot de passe provisoire n'est pas remplacé, seuls la lecture du profil,
 * la définition du mot de passe et la déconnexion sont autorisées (403 {@code PASSWORD_CHANGE_REQUIRED} sinon).
 * <p>
 * Placé après {@link JwtAuthFilter}. Volontairement pas un {@code @Component} : Spring Boot
 * l'enregistrerait aussi comme filtre servlet, hors de la chaîne de sécurité.
 */
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

    private static final RequestMatcher ALLOWED = new OrRequestMatcher(
            pathPattern(HttpMethod.GET,  "/api/auth/me"),
            pathPattern(HttpMethod.POST, "/api/auth/set-password"),
            pathPattern(HttpMethod.POST, "/api/auth/logout"));

    private final SecurityErrorWriter errorWriter;

    public PasswordChangeRequiredFilter(SecurityErrorWriter errorWriter) {
        this.errorWriter = errorWriter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (isPasswordChangeRequired() && !ALLOWED.matches(request)) {
            errorWriter.write(request, response, HttpStatus.FORBIDDEN,
                    ErrorMessages.PASSWORD_CHANGE_REQUIRED, ErrorCodes.PASSWORD_CHANGE_REQUIRED);
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean isPasswordChangeRequired() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                && authentication.getPrincipal() instanceof AppUserDetails user
                && user.isPasswordChangeRequired();
    }
}
