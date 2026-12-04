package com.dgtcp.gbufet_backend.auth.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.audit.service.RefusAuditRecorder;
import com.dgtcp.gbufet_backend.auth.dto.AuthResponseDTO;
import com.dgtcp.gbufet_backend.auth.protection.AccountLockout;
import com.dgtcp.gbufet_backend.auth.security.AppUserDetails;
import com.dgtcp.gbufet_backend.auth.security.UserProfiles;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Changement du profil actif d'un compte authentifié. Le profil demandé vient du client : il n'est jamais
 * cru, seulement comparé aux profils que la base attribue au compte. Le jeton n'est pas émis ici
 * (voir {@code AuthController}) : ce service valide, journalise et renvoie le profil complet.
 */
@Service
@RequiredArgsConstructor
public class ProfileSwitchService {

    public static final String ACTION = "PROFILE_SWITCH";
    public static final String ACTION_REFUSEE = "PROFILE_SWITCH_DENIED";

    private final UserRepository userRepository;
    private final UserProfiles userProfiles;
    private final AccountLockout accountLockout;
    private final AuditService auditService;
    private final RefusAuditRecorder refusAuditRecorder;
    private final AuthService authService;

    /**
     * Refus : {@link BusinessException} (400, message générique) et entrée FAILED écrite dans sa propre
     * transaction. Succès : entrée SUCCESS avec l'ancien et le nouveau profil.
     */
    @Transactional
    public AuthResponseDTO switchTo(AppUserDetails current, String requestedProfileId) {
        User user = userRepository.findByUsername(current.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.USER_NOT_FOUND));
        // Un compte verrouillé ne change pas de profil, même avec un jeton encore valide.
        if (accountLockout.isLocked(user)) {
            throw refuse(user, "compte verrouillé", ErrorMessages.PROFILE_UNAVAILABLE);
        }
        Role previous = userProfiles.requireHeld(user, current.getActiveRoleId());
        Role requested = findHeld(user, requestedProfileId);
        if (requested.getPublicId().equals(previous.getPublicId())) {
            throw refuse(user, "profil déjà actif", ErrorMessages.PROFILE_ALREADY_ACTIVE);
        }
        auditService.logAction(ACTION, "USER", user.getPublicId(),
                "Changement de profil actif: " + previous.getName().name() + " vers " + requested.getName().name(),
                AuditLog.ActionStatus.SUCCESS);
        return authService.getCurrentUser(user.getUsername(), requested.getPublicId());
    }

    /** Profil que le compte détient et qui est actif ; sinon refus sans dire lequel des deux manque. */
    private Role findHeld(User user, String requestedProfileId) {
        try {
            return userProfiles.requireHeld(user, requestedProfileId);
        } catch (BadCredentialsException e) {
            throw refuse(user, "profil non détenu ou désactivé", ErrorMessages.PROFILE_UNAVAILABLE);
        }
    }

    private BusinessException refuse(User user, String motif, String message) {
        refusAuditRecorder.operationRefusee(ACTION_REFUSEE, "USER", user.getPublicId(),
                "Changement de profil refusé (" + motif + ")");
        return new BusinessException(message);
    }
}
