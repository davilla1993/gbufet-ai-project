package com.dgtcp.gbufet_backend.auth.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.auth.dto.AuthResponseDTO;
import com.dgtcp.gbufet_backend.auth.dto.LoginRequestDTO;
import com.dgtcp.gbufet_backend.auth.dto.ProfilDTO;
import com.dgtcp.gbufet_backend.auth.protection.AccountLockout;
import com.dgtcp.gbufet_backend.auth.protection.LoginRateLimiter;
import com.dgtcp.gbufet_backend.auth.security.AppUserDetails;
import com.dgtcp.gbufet_backend.auth.security.CustomUserDetailsService;
import com.dgtcp.gbufet_backend.auth.security.JwtUtil;
import com.dgtcp.gbufet_backend.auth.security.UserProfiles;
import com.dgtcp.gbufet_backend.auth.twofa.dto.MfaRequiredDTO;
import com.dgtcp.gbufet_backend.auth.twofa.service.OtpFailures;
import com.dgtcp.gbufet_backend.auth.twofa.service.TwoFaService;
import com.dgtcp.gbufet_backend.auth.twofa.store.OtpVerification;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.exception.TooManyRequestsException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    /** Utilisateur du journal d'audit quand l'identifiant saisi ne correspond à aucun compte. */
    private static final String INCONNU = "inconnu";

    private final AuthenticationManager    authenticationManager;
    private final UserRepository           userRepository;
    private final JwtUtil                  jwtUtil;
    private final CustomUserDetailsService userDetailsService;
    private final AuditService             auditService;
    private final TwoFaService             twoFaService;
    private final LoginRateLimiter         loginRateLimiter;
    private final AccountLockout           accountLockout;
    private final UserProfiles             userProfiles;

    public record LoginResult(AuthResponseDTO authResponse, MfaRequiredDTO mfaRequired) {
        public boolean requiresMfa() { return mfaRequired != null; }
    }

    /** {@code noRollbackFor} : le compteur d'échecs et l'audit doivent survivre à l'exception. */
    @Transactional(noRollbackFor = {AuthenticationException.class, BusinessException.class, TooManyRequestsException.class})
    public LoginResult login(LoginRequestDTO dto, String clientIp) {
        acquireRateLimit(dto.getUsername(), clientIp);
        authenticate(dto);

        User user = findByUsername(dto.getUsername());
        assertPrincipalProfileActive(user);
        boolean twoFaEnabled = twoFaService.isEnabled();
        // Avec la 2FA, le compteur d'échecs n'est remis à zéro qu'après la validation du code.
        if (!twoFaEnabled) {
            accountLockout.recordSuccess(user);
        }
        assertTemporaryPasswordNotExpired(user);

        if (twoFaEnabled) {
            MfaRequiredDTO mfa = twoFaService.initiateVerification(user);
            auditService.logActionAs(user.getUsername(), "LOGIN_STEP1", "USER", user.getPublicId(),
                    "Mot de passe vérifié, code de connexion envoyé: " + user.getUsername(), AuditLog.ActionStatus.SUCCESS);
            return new LoginResult(null, mfa);
        }

        auditLogin(user, "Connexion de l'utilisateur: ");
        return new LoginResult(buildAuthResponse(user), null);
    }

    /** {@code noRollbackFor} : l'échec doit rester journalisé alors que l'exception remonte. */
    @Transactional(noRollbackFor = {BusinessException.class, BadCredentialsException.class})
    public AuthResponseDTO verifyTwoFa(String tempToken, String code) {
        OtpVerification verification = twoFaService.verify(tempToken, code);
        if (!verification.succeeded()) {
            auditOtpFailure(verification);
            int essaisCompte = isCodeGuess(verification)
                    ? onWrongCode(verification.username())
                    : Integer.MAX_VALUE;
            throw OtpFailures.toException(verification, essaisCompte);
        }
        User user = findByUsername(verification.username());
        if (accountLockout.isLocked(user)) {
            twoFaService.closeSessionsOf(user.getUsername());
            throw OtpFailures.accountLocked();
        }
        assertPrincipalProfileActive(user);
        accountLockout.recordSuccess(user);
        auditLogin(user, "Connexion de l'utilisateur (double authentification): ");
        return buildAuthResponse(user);
    }

    public void resendOtp(String tempToken) {
        twoFaService.resend(tempToken);
    }

    /** Révoque tous les jetons de l'utilisateur, y compris ceux ouverts sur d'autres postes. */
    public void logout(String username) {
        User user = findByUsername(username);
        user.revokeSessions();
        userRepository.save(user);
        auditService.logAction("LOGOUT", "USER", user.getPublicId(),
                "Déconnexion de l'utilisateur: " + username, AuditLog.ActionStatus.SUCCESS);
    }

    /** Un refus du limiteur (429) est journalisé ; l'utilisateur n'est renseigné que si l'identifiant est un compte existant. */
    private void acquireRateLimit(String username, String clientIp) {
        try {
            loginRateLimiter.acquire(clientIp, username);
        } catch (TooManyRequestsException e) {
            String auditUser = userRepository.findByUsername(username).map(User::getUsername).orElse(INCONNU);
            auditService.logActionAs(auditUser, "LOGIN_RATE_LIMITED", "USER", null,
                    "Connexion refusée, trop de tentatives (compte: " + auditUser + ")", AuditLog.ActionStatus.FAILED);
            throw e;
        }
    }

    private void authenticate(LoginRequestDTO dto) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword()));
        } catch (BadCredentialsException e) {
            onBadCredentials(dto.getUsername());
            throw e;
        } catch (LockedException e) {
            auditService.logActionAs(dto.getUsername(), "LOGIN_BLOCKED", "USER", null,
                    "Tentative de connexion sur un compte verrouillé: " + dto.getUsername(), AuditLog.ActionStatus.FAILED);
            throw e;
        } catch (DisabledException e) {
            auditService.logActionAs(dto.getUsername(), "LOGIN_DISABLED", "USER", null,
                    "Tentative de connexion sur un compte désactivé: " + dto.getUsername(), AuditLog.ActionStatus.FAILED);
            throw e;
        }
    }

    /** Mot de passe correct mais provisoire périmé : refus avant tout code 2FA ou jeton. */
    private void assertTemporaryPasswordNotExpired(User user) {
        if (user.isTemporaryPasswordExpired()) {
            auditService.logActionAs(user.getUsername(), "LOGIN_EXPIRED_PASSWORD", "USER", user.getPublicId(),
                    "Connexion refusée, mot de passe provisoire expiré: " + user.getUsername(), AuditLog.ActionStatus.FAILED);
            throw new BusinessException(ErrorMessages.TEMPORARY_PASSWORD_EXPIRED);
        }
    }

    /**
     * Identifiant inconnu ou mot de passe faux : même réponse au client. Seul un compte actif et non
     * verrouillé est décompté : sur un compte déjà verrouillé ou désactivé, un mot de passe faux ne
     * prolonge pas le verrou et ne relance pas de cycle.
     */
    private void onBadCredentials(String username) {
        // Colonne utilisateur : le compte s'il existe, sinon « inconnu » (le texte saisi peut être
        // un mot de passe tapé dans le mauvais champ ; il n'est donc jamais conservé).
        Optional<User> compte = userRepository.findByUsername(username);
        String action = compte.map(this::failedLoginAction).orElse("LOGIN_FAILED");
        auditService.logActionAs(compte.map(User::getUsername).orElse(INCONNU), action, "USER", null,
                "Identifiant ou mot de passe incorrect"
                        + compte.map(user -> ": " + user.getUsername()).orElse(""), AuditLog.ActionStatus.FAILED);
        compte.filter(this::isCountable).ifPresent(user -> {
            if (accountLockout.recordFailure(user)) {
                auditService.logActionAs(user.getUsername(), "ACCOUNT_LOCKED", "USER", user.getPublicId(),
                        "Compte verrouillé temporairement après des mots de passe incorrects: " + username,
                        AuditLog.ActionStatus.FAILED);
            }
        });
    }

    private boolean isCountable(User user) {
        return Boolean.TRUE.equals(user.getActive()) && !accountLockout.isLocked(user);
    }

    /** Mot de passe faux sur un compte verrouillé ou désactivé : action dédiée, non décomptée. */
    private String failedLoginAction(User user) {
        if (!Boolean.TRUE.equals(user.getActive())) return "LOGIN_FAILED_DISABLED";
        return accountLockout.isLocked(user) ? "LOGIN_FAILED_LOCKED" : "LOGIN_FAILED";
    }

    /** Connexion réussie : le profil ouvert est toujours le rôle principal (voir buildAuthResponse). */
    private void auditLogin(User user, String details) {
        auditService.logActionAs(user.getUsername(), "LOGIN", "USER", user.getPublicId(),
                details + user.getUsername(), AuditLog.ActionStatus.SUCCESS,
                userProfiles.principal(user).getName().name());
    }

    /** Seuls un code faux ou l'épuisement des essais comptent ; un code ou une session expirés ne sont pas une tentative. */
    private static boolean isCodeGuess(OtpVerification verification) {
        return verification.outcome() == OtpVerification.Outcome.WRONG_CODE
                || verification.outcome() == OtpVerification.Outcome.TOO_MANY_ATTEMPTS;
    }

    /**
     * Échec de code décompté sur le compte (même compteur que les mots de passe) ; au seuil, le compte est verrouillé.
     * @return les échecs encore possibles avant le verrouillage du compte (sans limite si le compte est introuvable)
     */
    private int onWrongCode(String username) {
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return Integer.MAX_VALUE;
        if (accountLockout.recordFailure(user)) {
            twoFaService.closeSessionsOf(user.getUsername());
            auditService.logActionAs(user.getUsername(), "ACCOUNT_LOCKED", "USER", user.getPublicId(),
                    "Compte verrouillé temporairement après des codes de connexion incorrects: " + user.getUsername(),
                    AuditLog.ActionStatus.FAILED);
            throw OtpFailures.accountLocked();
        }
        return accountLockout.remainingAttempts(user);
    }

    private void auditOtpFailure(OtpVerification verification) {
        String username = verification.username() != null ? verification.username() : INCONNU;
        auditService.logActionAs(username, "2FA_FAILED", "USER", null,
                "Échec de la double authentification (" + verification.outcome() + "): " + username,
                AuditLog.ActionStatus.FAILED);
    }

    /** Profil du compte pour son profil actif (celui du jeton), revalidé en base. */
    @Transactional(readOnly = true)
    public AuthResponseDTO getCurrentUser(String username, String activeProfileId) {
        User user = findByUsername(username);
        return buildAuthResponse(user, userProfiles.requireHeld(user, activeProfileId));
    }

    /** JWT à la version courante de l'utilisateur, sur son rôle principal ; transmis dans le cookie HttpOnly. */
    @Transactional(readOnly = true)
    public String issueToken(String username) {
        return issueToken(username, userProfiles.principal(findByUsername(username)).getPublicId());
    }

    /** JWT à la version courante de l'utilisateur, sur le profil donné (détenu et actif, sinon refus). */
    @Transactional(readOnly = true)
    public String issueToken(String username, String profilePublicId) {
        AppUserDetails userDetails = userDetailsService.loadForProfile(username, profilePublicId);
        return jwtUtil.generateToken(userDetails, findByUsername(username));
    }

    /** Connexion : toujours sur le rôle principal, qui doit être actif. */
    private AuthResponseDTO buildAuthResponse(User user) {
        Role principal = userProfiles.requireHeld(user, userProfiles.principal(user).getPublicId());
        return buildAuthResponse(user, principal);
    }

    private AuthResponseDTO buildAuthResponse(User user, Role activeProfile) {
        return AuthResponseDTO.builder()
                .publicId(user.getPublicId())
                .username(user.getUsername())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .role(user.getRole().getName().name())
                .profilActif(toProfil(activeProfile))
                .profilsDisponibles(userProfiles.available(user).stream().map(AuthService::toProfil).toList())
                .directionPublicId(user.getDirection() != null ? user.getDirection().getPublicId() : null)
                .directionCode(user.getDirection()     != null ? user.getDirection().getCode()     : null)
                .directionName(user.getDirection()     != null ? user.getDirection().getName()     : null)
                .matricule(user.getMatricule())
                .phoneNumber(user.getPhoneNumber())
                .posteLibelle(user.getPoste() != null ? user.getPoste().getName() : null)
                .permissions(new ArrayList<>(userProfiles.permissionsOf(activeProfile)))
                .firstLogin(Boolean.TRUE.equals(user.getFirstLogin()))
                .build();
    }

    private User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.USER_NOT_FOUND));
    }

    private static ProfilDTO toProfil(Role role) {
        return ProfilDTO.builder()
                .publicId(role.getPublicId())
                .nom(role.getName().name())
                .libelle(role.getDescription())
                .build();
    }

    /**
     * Connexion sur le rôle principal : s'il est désactivé, refus générique journalisé en FAILED, avant tout
     * LOGIN SUCCESS et avant la remise à zéro du compteur de verrouillage (le mot de passe était correct).
     */
    private void assertPrincipalProfileActive(User user) {
        try {
            userProfiles.requireHeld(user, userProfiles.principal(user).getPublicId());
        } catch (BadCredentialsException e) {
            auditService.logActionAs(user.getUsername(), "LOGIN_PROFILE_INACTIVE", "USER", user.getPublicId(),
                    "Connexion refusée, rôle principal désactivé: " + user.getUsername(), AuditLog.ActionStatus.FAILED);
            throw e;
        }
    }
}