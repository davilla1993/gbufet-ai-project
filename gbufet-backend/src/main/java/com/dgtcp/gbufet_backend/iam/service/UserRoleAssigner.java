package com.dgtcp.gbufet_backend.iam.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.RoleRepository;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Contrôle d'un seul bloc le rôle principal et les rôles additionnels demandés pour un compte
 * (assignable, actif, combinaison, non-cumul), avant toute modification ou tout enregistrement.
 * À appeler dans la transaction de création ou de modification du compte : un refus annule tout.
 */
@Component
@RequiredArgsConstructor
public class UserRoleAssigner {

    private final RoleRepository roleRepository;
    private final AdminSafeguards adminSafeguards;
    private final AuditService auditService;

    /** Rôles d'un compte à créer. Le rôle principal n'est jamais dupliqué parmi les additionnels. */
    public Assignment forNewUser(String rolePublicId, List<String> additionalPublicIds) {
        Role primary = findRole(rolePublicId);
        Set<Role> additional = findAdditional(additionalPublicIds, primary);
        adminSafeguards.assertAssignable(primary);
        adminSafeguards.assertActive(primary);
        additional.forEach(adminSafeguards::assertAssignable);
        additional.forEach(adminSafeguards::assertActive);
        adminSafeguards.assertRoleCombination(primary, additional);
        adminSafeguards.assertSeparationOfDuties(rolesOf(primary, additional));
        return new Assignment(primary, additional);
    }

    /**
     * Rôles d'un compte existant : un identifiant null laisse la valeur actuelle. Tout est contrôlé
     * avant la première modification ; seuls les changements sont contrôlés, et coupent la session.
     */
    public void applyToExistingUser(User user, String rolePublicId, List<String> additionalPublicIds) {
        if (rolePublicId == null && additionalPublicIds == null) {
            return;
        }
        Role primary = rolePublicId == null ? user.getRole() : findRole(rolePublicId);
        Set<Role> additional = additionalPublicIds == null
                ? user.getAdditionalRoles().stream()
                        .filter(r -> !r.getPublicId().equals(primary.getPublicId()))
                        .collect(Collectors.toCollection(LinkedHashSet::new))
                : findAdditional(additionalPublicIds, primary);

        boolean primaryChanged = !primary.getPublicId().equals(user.getRole().getPublicId());
        Set<String> heldIds = ids(user.getAdditionalRoles());
        boolean additionalChanged = !ids(additional).equals(heldIds);
        if (!primaryChanged && !additionalChanged) {
            return;
        }

        adminSafeguards.assertNotOwnAccount(user);
        if (primaryChanged) {
            adminSafeguards.assertAssignable(primary);
            adminSafeguards.assertActive(primary);
        }
        additional.stream().filter(r -> !heldIds.contains(r.getPublicId()))
                .forEach(r -> { adminSafeguards.assertAssignable(r); adminSafeguards.assertActive(r); });
        adminSafeguards.assertRoleCombination(primary, additional);
        adminSafeguards.assertSeparationOfDuties(rolesOf(primary, additional));

        String previousRole = String.valueOf(user.getRole().getName());
        String previousAdditional = roleNames(user.getAdditionalRoles());
        user.setRole(primary);
        user.getAdditionalRoles().clear();
        user.getAdditionalRoles().addAll(additional);
        user.revokeSessions();

        if (primaryChanged) {
            auditService.logAction("UPDATE_ROLE", "USER", user.getPublicId(),
                    "Changement de rôle pour: " + user.getUsername() + " : " + previousRole + " -> " + primary.getName(),
                    AuditLog.ActionStatus.SUCCESS);
        }
        if (additionalChanged) {
            auditService.logAction("UPDATE_ADDITIONAL_ROLES", "USER", user.getPublicId(),
                    "Rôles additionnels mis à jour pour: " + user.getUsername()
                            + " : [" + previousAdditional + "] -> [" + roleNames(additional) + "]",
                    AuditLog.ActionStatus.SUCCESS);
        }
    }

    public record Assignment(Role primary, Set<Role> additional) { }

    private Role findRole(String rolePublicId) {
        return roleRepository.findByPublicId(rolePublicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.ROLE_NOT_FOUND));
    }

    private Set<Role> findAdditional(List<String> publicIds, Role primary) {
        Set<Role> roles = new LinkedHashSet<>();
        if (publicIds == null) {
            return roles;
        }
        for (String publicId : publicIds) {
            Role role = findRole(publicId);
            if (!role.getPublicId().equals(primary.getPublicId())) {
                roles.add(role);
            }
        }
        return roles;
    }

    private static Set<String> ids(Collection<Role> roles) {
        return roles.stream().map(Role::getPublicId).collect(Collectors.toCollection(HashSet::new));
    }

    private static List<Role> rolesOf(Role primary, Collection<Role> additional) {
        List<Role> roles = new ArrayList<>();
        roles.add(primary);
        roles.addAll(additional);
        return roles;
    }

    private static String roleNames(Collection<Role> roles) {
        return roles.stream().map(r -> r.getName().name()).sorted().collect(Collectors.joining(", "));
    }
}
