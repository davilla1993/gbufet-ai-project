package com.dgtcp.gbufet_backend.auth.controller;

import com.dgtcp.gbufet_backend.auth.dto.AuthResponseDTO;
import com.dgtcp.gbufet_backend.auth.dto.ChangePasswordDTO;
import com.dgtcp.gbufet_backend.auth.dto.ChangeProfilDTO;
import com.dgtcp.gbufet_backend.auth.dto.LoginRequestDTO;
import com.dgtcp.gbufet_backend.auth.dto.SetPasswordDTO;
import com.dgtcp.gbufet_backend.auth.security.AppUserDetails;
import com.dgtcp.gbufet_backend.auth.security.AuthCookie;
import com.dgtcp.gbufet_backend.auth.service.AuthService;
import com.dgtcp.gbufet_backend.auth.service.PasswordService;
import com.dgtcp.gbufet_backend.auth.service.ProfileSwitchService;
import com.dgtcp.gbufet_backend.auth.twofa.dto.ResendOtpRequestDTO;
import com.dgtcp.gbufet_backend.auth.twofa.dto.VerifyTwoFaRequestDTO;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Le JWT n'apparaît jamais dans le corps des réponses : il est posé dans le cookie HttpOnly
 * ({@link AuthCookie}) et le corps ne contient que le profil de l'utilisateur.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService     authService;
    private final PasswordService passwordService;
    private final AuthCookie      authCookie;
    private final ProfileSwitchService profileSwitchService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequestDTO dto, HttpServletRequest request) {
        // X-Forwarded-For n'est retenu par Tomcat que venant d'un proxy de confiance (server.tomcat.remoteip).
        AuthService.LoginResult result = authService.login(dto, request.getRemoteAddr());
        if (result.requiresMfa()) {
            return ResponseEntity.ok(result.mfaRequired());
        }
        return withTokenCookie(result.authResponse());
    }

    @PostMapping("/verify-2fa")
    public ResponseEntity<AuthResponseDTO> verifyTwoFa(@Valid @RequestBody VerifyTwoFaRequestDTO dto) {
        return withTokenCookie(authService.verifyTwoFa(dto.getTempToken(), dto.getCode()));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<Void> resendOtp(@Valid @RequestBody ResendOtpRequestDTO dto) {
        authService.resendOtp(dto.getTempToken());
        return ResponseEntity.ok().build();
    }

    /** Profil de l'utilisateur connecté : sert aussi au frontend à restaurer la session au chargement. */
    @GetMapping("/me")
    public ResponseEntity<AuthResponseDTO> me(@AuthenticationPrincipal AppUserDetails user) {
        return ResponseEntity.ok(authService.getCurrentUser(user.getUsername(), user.getActiveRoleId()));
    }

    /**
     * Ouvert sans authentification : le cookie est effacé même si le jeton est déjà expiré ou révoqué.
     * Un jeton valide est en plus révoqué côté serveur (toutes les sessions de l'utilisateur).
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AppUserDetails user) {
            authService.logout(user.getUsername());
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, authCookie.clear().toString())
                .build();
    }

    /**
     * Change le profil actif du compte et réémet le cookie (mêmes attributs et durée). Le jeton remplacé reste
     * valable jusqu'à son expiration, {@code tokenVersion} n'étant volontairement pas incrémenté : même compte, avec
     * un profil qu'il détient déjà, donc aucune élévation. Authentification exigée ; bloquée par
     * {@code PasswordChangeRequiredFilter} tant que le mot de passe provisoire n'est pas remplacé.
     */
    @PostMapping("/profil-actif")
    public ResponseEntity<AuthResponseDTO> switchProfile(@AuthenticationPrincipal AppUserDetails user,
                                                         @Valid @RequestBody ChangeProfilDTO dto) {
        AuthResponseDTO profile = profileSwitchService.switchTo(user, dto.getProfilPublicId());
        return withTokenCookie(profile, profile.getProfilActif().getPublicId());
    }

    /** Le changement de mot de passe révoque les jetons existants : un nouveau est posé dans le cookie. */
    @PatchMapping("/change-password")
    public ResponseEntity<AuthResponseDTO> changePassword(@AuthenticationPrincipal AppUserDetails user,
                                                          @Valid @RequestBody ChangePasswordDTO dto) {
        passwordService.changePassword(user.getUsername(), dto.getCurrentPassword(), dto.getNewPassword());
        return withTokenCookie(authService.getCurrentUser(user.getUsername(), user.getActiveRoleId()),
                user.getActiveRoleId());
    }

    @PostMapping("/set-password")
    public ResponseEntity<AuthResponseDTO> setPassword(@AuthenticationPrincipal AppUserDetails user,
                                                       @Valid @RequestBody SetPasswordDTO dto) {
        passwordService.setInitialPassword(user.getUsername(), dto.getNewPassword());
        return withTokenCookie(authService.getCurrentUser(user.getUsername(), user.getActiveRoleId()),
                user.getActiveRoleId());
    }

    /** Connexion : jeton sur le rôle principal. */
    private ResponseEntity<AuthResponseDTO> withTokenCookie(AuthResponseDTO profile) {
        return withToken(profile, authService.issueToken(profile.getUsername()));
    }

    /** Jeton réémis en conservant le profil actif donné. */
    private ResponseEntity<AuthResponseDTO> withTokenCookie(AuthResponseDTO profile, String activeProfileId) {
        return withToken(profile, authService.issueToken(profile.getUsername(), activeProfileId));
    }

    private ResponseEntity<AuthResponseDTO> withToken(AuthResponseDTO profile, String token) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, authCookie.issue(token).toString())
                .body(profile);
    }
}
