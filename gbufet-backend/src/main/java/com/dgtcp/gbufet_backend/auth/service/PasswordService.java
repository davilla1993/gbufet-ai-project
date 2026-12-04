package com.dgtcp.gbufet_backend.auth.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.auth.protection.AccountLockout;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mot de passe de l'utilisateur connecté : définition au premier login
 * (mot de passe provisoire attribué par l'admin) et changement volontaire.
 * La conformité à la règle de mot de passe est vérifiée en amont par {@code @StrongPassword}.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PasswordService {

    private final UserRepository  userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService    auditService;
    private final AccountLockout  accountLockout;

    /** {@code noRollbackFor} : le compteur d'échecs et l'audit doivent survivre à l'exception. */
    @Transactional(noRollbackFor = BusinessException.class)
    public void changePassword(String username, String currentPassword, String newPassword) {
        User user = findByUsername(username);
        assertCurrentPasswordMatches(user, currentPassword);
        assertTemporaryPasswordNotExpired(user);
        assertNotReused(user, newPassword);
        accountLockout.recordSuccess(user);
        updatePassword(user, newPassword);
        auditService.logAction("CHANGE_PASSWORD", "USER", user.getPublicId(),
                "Changement de mot de passe: " + user.getUsername(), AuditLog.ActionStatus.SUCCESS);
    }

    /** Réservé au premier login : le mot de passe provisoire tient lieu de mot de passe actuel. */
    public void setInitialPassword(String username, String newPassword) {
        User user = findByUsername(username);
        assertPasswordChangeRequired(user);
        assertNotReused(user, newPassword);
        updatePassword(user, newPassword);
        auditService.logAction("SET_PASSWORD", "USER", user.getPublicId(),
                "Définition du mot de passe (premier login): " + user.getUsername(), AuditLog.ActionStatus.SUCCESS);
    }

    /**
     * Échecs décomptés sur le compte (même compteur que la connexion). Compte verrouillé : refus sans
     * tester le mot de passe. Au seuil, le verrou ne bloque que les nouvelles connexions ; la session
     * en cours reste ouverte et l'agent garde un message clair.
     */
    private void assertCurrentPasswordMatches(User user, String currentPassword) {
        if (accountLockout.isLocked(user)) {
            throw new BusinessException(ErrorMessages.PASSWORD_ATTEMPTS_EXCEEDED);
        }
        if (passwordEncoder.matches(currentPassword, user.getPassword())) {
            return;
        }
        auditService.logAction("CHANGE_PASSWORD", "USER", user.getPublicId(),
                "Mot de passe actuel incorrect lors d'un changement: " + user.getUsername(), AuditLog.ActionStatus.FAILED);
        if (accountLockout.recordFailure(user)) {
            auditService.logAction("ACCOUNT_LOCKED", "USER", user.getPublicId(),
                    "Compte verrouillé temporairement après des mots de passe incorrects: " + user.getUsername(),
                    AuditLog.ActionStatus.FAILED);
            throw new BusinessException(ErrorMessages.PASSWORD_ATTEMPTS_EXCEEDED);
        }
        throw new BusinessException(ErrorMessages.CURRENT_PASSWORD_INCORRECT);
    }

    private void assertPasswordChangeRequired(User user) {
        if (!Boolean.TRUE.equals(user.getFirstLogin())) {
            throw new BusinessException(ErrorMessages.PASSWORD_ALREADY_SET);
        }
        assertTemporaryPasswordNotExpired(user);
    }

    /** Un jeton émis avant l'échéance ne doit pas permettre de changer le mot de passe après. */
    private void assertTemporaryPasswordNotExpired(User user) {
        if (user.isTemporaryPasswordExpired()) {
            throw new BusinessException(ErrorMessages.TEMPORARY_PASSWORD_EXPIRED);
        }
    }

    private void assertNotReused(User user, String newPassword) {
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BusinessException(ErrorMessages.PASSWORD_REUSED);
        }
    }

    private void updatePassword(User user, String newPassword) {
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setFirstLogin(false);
        user.clearTemporaryPasswordValidity();
        // Coupe les autres sessions ; l'appelant reçoit un nouveau jeton (AuthController).
        user.revokeSessions();
        userRepository.save(user);
    }

    private User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.USER_NOT_FOUND));
    }
}
