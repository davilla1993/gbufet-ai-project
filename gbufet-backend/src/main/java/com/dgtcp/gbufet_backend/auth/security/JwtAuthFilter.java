package com.dgtcp.gbufet_backend.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);

    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;
    private final AuthCookie authCookie;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        // Le jeton n'arrive que par le cookie HttpOnly (plus d'en-tête Authorization).
        String token = authCookie.read(request).orElse(null);
        if (token == null) {
            chain.doFilter(request, response);
            return;
        }
        // Jeton refusé : la requête continue sans authentification (401 si la route l'exige).
        try {
            Claims claims = jwtUtil.extractAllClaims(token);
            String username = claims.getSubject();
            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                // Profil du jeton redemandé à la base : détenu et actif, sinon exception (jamais de repli).
                AppUserDetails userDetails =
                        userDetailsService.loadForProfile(username, jwtUtil.activeProfileOf(claims));
                if (jwtUtil.isTokenValid(claims, userDetails)) {
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                } else {
                    log.debug("Jeton refusé pour {} : session révoquée ou compte désactivé ({} {})",
                            username, request.getMethod(), request.getRequestURI());
                }
            }
        } catch (JwtException | IllegalArgumentException | AuthenticationException e) {
            log.debug("Jeton refusé ({} {}) : {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        }

        chain.doFilter(request, response);
    }
}
