package com.dgtcp.gbufet_backend.auth.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

/**
 * Cookie qui porte le JWT entre le navigateur et l'API.
 * <ul>
 *   <li>{@code HttpOnly} : illisible par le JavaScript de la page (un script injecté ne peut pas le voler) ;</li>
 *   <li>{@code SameSite=Strict} : jamais envoyé par une requête partie d'un autre site (protection CSRF) ;</li>
 *   <li>{@code Secure} (production) : envoyé seulement en HTTPS.</li>
 * </ul>
 */
@Component
public class AuthCookie {

    static final String NAME = "GBUFET_TOKEN";

    private final boolean secure;
    private final Duration maxAge;
    /** Chemin de l'API, préfixe de l'application compris (ex. /sygefe/api en production). */
    private final String path;

    public AuthCookie(@Value("${app.security.cookie-secure}") boolean secure,
                      @Value("${app.jwt.expiration}") long expirationMillis,
                      @Value("${server.servlet.context-path:}") String contextPath) {
        this.secure = secure;
        this.maxAge = Duration.ofMillis(expirationMillis);
        this.path = contextPath.replaceAll("/+$", "") + "/api";
    }

    public ResponseCookie issue(String token) {
        return build(token, maxAge);
    }

    /** Remplace le cookie par un cookie vide déjà expiré : le navigateur le supprime. */
    public ResponseCookie clear() {
        return build("", Duration.ZERO);
    }

    public Optional<String> read(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        return Arrays.stream(cookies)
                .filter(cookie -> NAME.equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(value -> !value.isBlank())
                .findFirst();
    }

    private ResponseCookie build(String value, Duration age) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(path)
                .maxAge(age)
                .build();
    }
}
