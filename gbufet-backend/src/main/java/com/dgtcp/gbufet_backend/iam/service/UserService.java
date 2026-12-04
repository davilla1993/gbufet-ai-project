package com.dgtcp.gbufet_backend.iam.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.auth.protection.AccountLockout;
import com.dgtcp.gbufet_backend.auth.protection.LoginRateLimiter;
import com.dgtcp.gbufet_backend.iam.dto.UserCreateDTO;
import com.dgtcp.gbufet_backend.iam.dto.UserDTO;
import com.dgtcp.gbufet_backend.iam.dto.UserFilter;
import com.dgtcp.gbufet_backend.iam.dto.UserUpdateDTO;
import com.dgtcp.gbufet_backend.iam.mapper.UserMapper;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.iam.repository.UserSpecifications;
import com.dgtcp.gbufet_backend.organisation.model.Direction;
import com.dgtcp.gbufet_backend.organisation.model.Poste;
import com.dgtcp.gbufet_backend.organisation.repository.DirectionRepository;
import com.dgtcp.gbufet_backend.organisation.repository.PosteRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final DirectionRepository directionRepository;
    private final PosteRepository posteRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final TemporaryPasswordGenerator temporaryPasswordGenerator;
    private final AccountLockout accountLockout;
    private final LoginRateLimiter loginRateLimiter;
    private final AdminSafeguards adminSafeguards;
    private final TemporaryPasswordMailer temporaryPasswordMailer;
    private final RowLocker rowLocker;
    private final UserRoleAssigner userRoleAssigner;

    /** Le mot de passe provisoire est envoyé à l'agent par email ; si l'envoi échoue, le compte n'est pas créé. */
    public UserDTO createUser(UserCreateDTO dto) {
        Direction direction = directionRepository.findByPublicId(dto.getDirectionPublicId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

        // Tous les rôles sont contrôlés avant tout enregistrement ni envoi d'email.
        UserRoleAssigner.Assignment roles = userRoleAssigner.forNewUser(dto.getRolePublicId(), dto.getAdditionalRolePublicIds());
        Role role = roles.primary();

        Poste poste = posteRepository.findByPublicId(dto.getPostePublicId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        assertDirectionActive(direction);
        assertPosteActive(poste);
        assertIdentifiantsLibres(dto);

        String temporaryPassword = temporaryPasswordGenerator.generate();
        User user = User.builder()
                .username(dto.getUsername())
                .password(passwordEncoder.encode(temporaryPassword))
                .matricule(dto.getMatricule())
                .lastName(formatLastName(dto.getLastName()))
                .firstName(formatFirstName(dto.getFirstName()))
                .email(dto.getEmail())
                .phoneNumber(dto.getPhoneNumber())
                .poste(poste)
                .direction(direction)
                .role(role)
                .active(true)
                .firstLogin(true)
                .build();

        user.startTemporaryPasswordValidity();
        user.getAdditionalRoles().addAll(roles.additional());

        User savedUser = userRepository.save(user);
        temporaryPasswordMailer.sendNewAccount(savedUser, temporaryPassword);
        auditService.logAction("CREATE", "USER", savedUser.getPublicId(),
                "Création de l'utilisateur: " + savedUser.getUsername() + " (mot de passe provisoire envoyé à " + savedUser.getEmail() + ")",
                AuditLog.ActionStatus.SUCCESS);
        return userMapper.toDto(savedUser);
    }

    /** Doublons refusés avec un message clair (la contrainte unique couvre le cas de deux envois simultanés). */
    private void assertIdentifiantsLibres(UserCreateDTO dto) {
        if (userRepository.existsByUsernameIgnoreCase(dto.getUsername())) {
            throw new BusinessException(ErrorMessages.USER_USERNAME_EXISTS);
        }
        if (userRepository.existsByEmailIgnoreCase(dto.getEmail())) {
            throw new BusinessException(ErrorMessages.USER_EMAIL_EXISTS);
        }
        if (userRepository.existsByMatriculeIgnoreCase(dto.getMatricule())) {
            throw new BusinessException(ErrorMessages.USER_MATRICULE_EXISTS);
        }
    }

    @Transactional(readOnly = true)
    public Page<UserDTO> getAllUsers(UserFilter filter, Pageable pageable) {
        return userRepository.findAll(UserSpecifications.matching(filter), pageable)
                .map(userMapper::toDto);
    }

    public UserDTO updateUser(String publicId, UserUpdateDTO dto) {
        User user = userRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.USER_NOT_FOUND));
        rowLocker.lock(user);
        adminSafeguards.assertNotAuditorAccount(user);
        // L'email est figé à la création : un client qui en envoie un autre est refusé, jamais ignoré en silence.
        if (dto.getEmail() != null && !dto.getEmail().trim().equalsIgnoreCase(user.getEmail())) {
            throw new BusinessException(ErrorMessages.USER_EMAIL_NOT_MODIFIABLE);
        }

        Poste poste = posteRepository.findByPublicId(dto.getPosteId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

        Direction direction = directionRepository.findByPublicId(dto.getDirectionId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

        // Un compte déjà rattaché à une direction ou un poste désactivé le garde ; seul un changement est contrôlé.
        if (user.getDirection() == null || !direction.getPublicId().equals(user.getDirection().getPublicId())) {
            assertDirectionActive(direction);
        }
        if (user.getPoste() == null || !poste.getPublicId().equals(user.getPoste().getPublicId())) {
            assertPosteActive(poste);
        }

        // Rôles contrôlés et appliqués avant l'enregistrement : un refus (profil ou rôle) annule toute la transaction.
        userRoleAssigner.applyToExistingUser(user, dto.getRolePublicId(), dto.getAdditionalRolePublicIds());

        java.util.List<String> changes = new java.util.ArrayList<>();
        addChange(changes, "nom", user.getLastName(), formatLastName(dto.getNom()));
        addChange(changes, "prénom", user.getFirstName(), formatFirstName(dto.getPrenom()));
        addChange(changes, "téléphone", user.getPhoneNumber(), dto.getPhoneNumber());
        addChange(changes, "poste", user.getPoste() == null ? null : user.getPoste().getName(), poste.getName());
        addChange(changes, "direction", user.getDirection() == null ? null : user.getDirection().getName(), direction.getName());

        user.setLastName(formatLastName(dto.getNom()));
        user.setFirstName(formatFirstName(dto.getPrenom()));
        user.setPhoneNumber(dto.getPhoneNumber());
        user.setPoste(poste);
        // La direction figure dans le jeton : l'agent doit se reconnecter pour voir son nouveau périmètre.
        if (user.getDirection() == null || !direction.getPublicId().equals(user.getDirection().getPublicId())) {
            user.revokeSessions();
        }
        user.setDirection(direction);

        User saved = userRepository.save(user);
        auditService.logAction("UPDATE", "USER", saved.getPublicId(), "Mise à jour du profil utilisateur: " + saved.getUsername()
                        + (changes.isEmpty() ? " (aucun changement)" : " | " + String.join("; ", changes)),
                AuditLog.ActionStatus.SUCCESS);
        return userMapper.toDto(saved);
    }

    public void toggleUserStatus(String publicId) {
        User user = userRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.USER_NOT_FOUND));

        adminSafeguards.assertNotOwnAccount(user);
        adminSafeguards.assertNotAuditorAccount(user);
        boolean newStatus = !user.getActive();
        user.setActive(newStatus);
        if (!newStatus) {
            user.revokeSessions();
        }
        userRepository.save(user);

        String action = newStatus ? "ACTIVATION" : "DÉSACTIVATION";
    auditService.logAction("UPDATE_STATUS", "USER", publicId, action + " de l'utilisateur: " + user.getUsername(), AuditLog.ActionStatus.SUCCESS);
    }

    /**
     * Le mot de passe provisoire part par email à l'agent (l'administrateur ne le voit pas) ;
     * si l'envoi échoue, l'ancien mot de passe reste valable.
     * @return l'adresse à laquelle il a été envoyé
     */
    public String resetPassword(String publicId) {
        User user = userRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.USER_NOT_FOUND));
        adminSafeguards.assertNotOwnAccount(user);
        adminSafeguards.assertNotAuditorAccount(user);

        String tempPassword = temporaryPasswordGenerator.generate();
        user.setPassword(passwordEncoder.encode(tempPassword));
        user.setFirstLogin(true);
        user.startTemporaryPasswordValidity();
        user.revokeSessions();
        userRepository.save(user);
        temporaryPasswordMailer.sendReset(user, tempPassword);

        auditService.logAction("RESET_PASSWORD", "USER", publicId,
                "Réinitialisation du mot de passe par l'admin pour: " + user.getUsername() + " (envoyé à " + user.getEmail() + ")",
                AuditLog.ActionStatus.SUCCESS);

        return user.getEmail();
    }

    /** Lève le verrou posé après des mots de passe incorrects, et la limite de tentatives de l'identifiant. */
    public void unlockUser(String publicId) {
        User user = userRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.USER_NOT_FOUND));
        adminSafeguards.assertNotAuditorAccount(user);

        if (!accountLockout.isLocked(user)) {
            throw new BusinessException(ErrorMessages.ACCOUNT_NOT_LOCKED);
        }
        accountLockout.unlock(user);
        loginRateLimiter.release(user.getUsername());
        userRepository.save(user);

        auditService.logAction("ACCOUNT_UNLOCKED", "USER", publicId,
                "Déverrouillage du compte par l'admin pour: " + user.getUsername(), AuditLog.ActionStatus.SUCCESS);
    }

    private static void assertDirectionActive(Direction direction) {
        if (!Boolean.TRUE.equals(direction.getActive())) {
            throw new BusinessException(String.format(ErrorMessages.DIRECTION_INACTIVE, direction.getName()));
        }
    }

    private static void assertPosteActive(Poste poste) {
        if (!Boolean.TRUE.equals(poste.getActive())) {
            throw new BusinessException(String.format(ErrorMessages.POSTE_INACTIVE, poste.getName()));
        }
    }

    /** Ajoute « libellé: avant -> après » si la valeur change (null affiché comme vide). */
    private static void addChange(java.util.List<String> changes, String label, String before, String after) {
        String b = before == null ? "" : before;
        String a = after == null ? "" : after;
        if (!b.equals(a)) {
            changes.add(label + ": " + b + " -> " + a);
        }
    }

    private String formatLastName(String name) {
        if (name == null) return "";
        return name.trim().toUpperCase();
    }

    private String formatFirstName(String name) {
        if (name == null) return "";
        String text = name.trim().toLowerCase();
        StringBuilder sb = new StringBuilder();
        boolean nextTitleCase = true;

        for (char c : text.toCharArray()) {
            if (Character.isSpaceChar(c) || c == '-' || c == '\'') {
                sb.append(c);
                nextTitleCase = true;
            } else if (nextTitleCase) {
                sb.append(Character.toUpperCase(c));
                nextTitleCase = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}


