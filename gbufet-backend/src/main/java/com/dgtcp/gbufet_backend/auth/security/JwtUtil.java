package com.dgtcp.gbufet_backend.auth.security;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.model.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class JwtUtil {

    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.expiration}")
    private long expiration;

    private static final int MIN_SECRET_LENGTH = 64;
    private static final String TOKEN_VERSION_CLAIM = "ver";
    /** publicId du rôle actif. */
    private static final String ACTIVE_PROFILE_CLAIM = "profile";

    /** Une clé courte se casse par force brute, et qui la casse fabrique des jetons à volonté : refus de démarrer. */
    @PostConstruct
    void checkSecret() {
        if (secret == null || secret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalStateException("JWT_SECRET doit contenir au moins " + MIN_SECRET_LENGTH
                    + " caractères (générer : openssl rand -base64 64).");
        }
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** Le profil actif du jeton est celui des {@code userDetails} (déjà validé par {@link UserProfiles}). */
    public String generateToken(AppUserDetails userDetails, User user) {
        List<String> permissions = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        // Tous les rôles effectifs : principal + rôles additionnels accordés
        List<String> allRoles = new java.util.ArrayList<>();
        allRoles.add(user.getRole().getName().name());
        user.getAdditionalRoles().forEach(r -> {
            String name = r.getName().name();
            if (!allRoles.contains(name)) allRoles.add(name);
        });

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("publicId",  user.getPublicId())
                .claim("role",      user.getRole().getName().name())
                .claim("roles",     allRoles)
                .claim("directionPublicId", user.getDirection() != null ? user.getDirection().getPublicId() : null)
                .claim("directionCode",     user.getDirection() != null ? user.getDirection().getCode() : null)
                .claim("permissions", permissions)
                .claim(TOKEN_VERSION_CLAIM, user.getTokenVersion())
                .claim(ACTIVE_PROFILE_CLAIM, userDetails.getActiveRoleId())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }

    /** Vérifie signature et expiration : lève une {@link io.jsonwebtoken.JwtException} sinon. */
    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** Profil actif porté par le jeton ; {@code null} pour un ancien jeton sans ce claim (refusé ensuite). */
    public String activeProfileOf(Claims claims) {
        return claims.get(ACTIVE_PROFILE_CLAIM, String.class);
    }

    /**
     * Jeton encore valable pour ce compte : actif, émis avec la version courante
     * (un changement de mot de passe, de rôle ou une déconnexion la fait évoluer) et porteur du profil actif
     * chargé (sans claim de profil, le jeton est refusé).
     */
    public boolean isTokenValid(Claims claims, AppUserDetails user) {
        return user.getUsername().equals(claims.getSubject())
                && user.isEnabled()
                && user.getActiveRoleId().equals(activeProfileOf(claims))
                && Integer.valueOf(user.getTokenVersion()).equals(claims.get(TOKEN_VERSION_CLAIM, Integer.class));
    }
}


