package com.dgtcp.gbufet_backend.iam.service;

import com.dgtcp.gbufet_backend.audit.service.RefusAuditRecorder;
import com.dgtcp.gbufet_backend.iam.enums.RoleName;
import com.dgtcp.gbufet_backend.iam.model.Permission;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cantonne l'administrateur à la gestion des comptes : il ne peut ni se donner de pouvoirs
 * métier par son propre compte, ni enrichir le rôle ADMIN, ni cumuler ce rôle avec un rôle métier.
 *
 * Il ne peut pas non plus agir sur l'auditeur, qui contrôle ses actions (séparation des tâches) :
 * comptes auditeur, attribution du rôle AUDITOR et permissions de ce rôle sont hors de portée de
 * l'application ; ils se gèrent dans la base (docs/scripts/init.sql, docs/scripts/auditeur.sql).
 */
@Component
@RequiredArgsConstructor
public class AdminSafeguards {

    private final RefusAuditRecorder refusAuditRecorder;

    /**
     * Permissions de gestion (comptes, référentiels) : les seules admises dans le rôle ADMIN.
     * Ni audit:read ni menu:supervision : le journal d'audit est réservé à l'auditeur.
     */
    static final Set<String> ADMIN_PERMISSIONS = Set.of(
            "user:read", "user:write", "role:read", "role:write",
            "direction:read", "direction:write", "poste:read", "poste:write",
            "2fa:manage", "dashboard:admin",
            "menu:admin", "scope:all-directions");

    /** Permissions de gestion des comptes : seul le rôle ADMIN peut les détenir. */
    static final Set<String> IAM_ONLY = Set.of(
            "user:read", "user:write", "role:read", "role:write", "poste:read", "poste:write", "direction:write",
            "2fa:manage", "dashboard:admin", "menu:admin");

    /** Permissions de supervision : jamais attribuables depuis l'application (gérées dans la base). */
    static final Set<String> AUDIT_ONLY = Set.of("audit:read", "menu:supervision", "dashboard:auditor");

    /**
     * Réservation d'une permission, pour l'affichage : « AUDIT » (jamais attribuable depuis
     * l'application), « ADMIN » (rôle Administrateur seulement), sinon null. Le contrôle reste
     * {@link #assertPermissionAllowed}.
     */
    public static String reservation(String permissionName) {
        if (AUDIT_ONLY.contains(permissionName)) return "AUDIT";
        if (IAM_ONLY.contains(permissionName)) return "ADMIN";
        return null;
    }

    /** Paires que ni un rôle ni l'ensemble des rôles d'un compte ne peuvent réunir. */
    private static final List<String[]> INCOMPATIBLE_PAIRS = List.of(
            new String[] {"liquidation:write", "liquidation:validate"},
            new String[] {"liquidation:write", "liquidation:approve"},
            new String[] {"compte:write", "compte:validate"},
            new String[] {"budget:create", "budget:validate"},
            new String[] {"budget:create", "budget:adopt"},
            new String[] {"budget:corriger-rejet", "budget:validate"},
            new String[] {"budget:corriger-rejet", "budget:adopt"},
            new String[] {"virement:write", "amenagement:validate"},
            new String[] {"liquidation:write", "compte:overdraft"},
            // Clôtures : celui qui vise ne clôture pas
            new String[] {"cloture:visa-budget", "trimestre:write"},
            new String[] {"cloture:visa-budget", "exercice:display"},
            new String[] {"cloture:visa-compte", "exercice:display"});

    /** Compte auditeur (rôle principal ou additionnel) : en lecture seule dans l'application. */
    public void assertNotAuditorAccount(User target) {
        boolean auditor = isAuditor(target.getRole())
                || target.getAdditionalRoles().stream().anyMatch(AdminSafeguards::isAuditor);
        if (auditor) {
            throw refuse("USER", target.getPublicId(), target.getUsername(), ErrorMessages.AUDITOR_ACCOUNT_PROTECTED);
        }
    }

    /** Le rôle AUDITOR ne s'attribue pas depuis l'application (création, rôle principal, délégation). */
    public void assertAssignable(Role role) {
        if (isAuditor(role)) {
            throw refuse("ROLE", role.getPublicId(), "rôle " + role.getName(), ErrorMessages.AUDITOR_ROLE_NOT_ASSIGNABLE);
        }
    }

    /** Un rôle désactivé ne s'attribue pas (un compte qui le détient déjà le garde, sans effet). */
    public void assertActive(Role role) {
        if (!Boolean.TRUE.equals(role.getActive())) {
            throw refuse("ROLE", role.getPublicId(), "rôle " + role.getName(),
                    String.format(ErrorMessages.ROLE_INACTIVE, role.getName()));
        }
    }

    /** Le rôle ADMIN ne se désactive pas : la gestion des comptes serait perdue. */
    public void assertNotAdminDeactivation(Role role) {
        if (isAdmin(role) && Boolean.TRUE.equals(role.getActive())) {
            throw refuse("ROLE", role.getPublicId(), "rôle " + role.getName(), ErrorMessages.ADMIN_ROLE_NOT_DEACTIVABLE);
        }
    }

    /** user:write et role:write ne se retirent pas du rôle ADMIN. */
    public void assertPermissionRemovable(Role role, Permission permission) {
        String name = permission.getName();
        if (isAdmin(role) && ("user:write".equals(name) || "role:write".equals(name))) {
            throw refuse("ROLE", role.getPublicId(), "rôle " + role.getName() + ", permission " + name,
                    String.format(ErrorMessages.ADMIN_PERMISSION_REQUIRED, name));
        }
    }

    /** Ni les permissions ni l'état du rôle AUDITOR ne se modifient depuis l'application. */
    public void assertRoleEditable(Role role) {
        if (isAuditor(role)) {
            throw refuse("ROLE", role.getPublicId(), "rôle " + role.getName(), ErrorMessages.AUDITOR_ROLE_PROTECTED);
        }
    }

    /** Rôle, rôles additionnels, état et mot de passe du compte connecté ne se modifient pas depuis l'écran Utilisateurs. */
    public void assertNotOwnAccount(User target) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && target.getUsername().equals(auth.getName())) {
            throw refuse("USER", target.getPublicId(), target.getUsername(), ErrorMessages.OWN_ACCOUNT_MODIFICATION);
        }
    }

    public void assertRoleCombination(Role primary, Collection<Role> additional) {
        boolean adminPrimary = isAdmin(primary);
        boolean adminAdditional = additional.stream().anyMatch(AdminSafeguards::isAdmin);
        if (adminAdditional || (adminPrimary && !additional.isEmpty())) {
            throw refuse("ROLE", primary.getPublicId(), "rôle " + primary.getName(), ErrorMessages.ADMIN_ROLE_NOT_COMBINABLE);
        }
    }

    public void assertPermissionAllowed(Role role, Permission permission) {
        String name = permission.getName();
        String cible = "rôle " + role.getName() + ", permission " + name;
        if (AUDIT_ONLY.contains(name)) {
            throw refuse("ROLE", role.getPublicId(), cible, String.format(ErrorMessages.AUDIT_PERMISSION_NOT_ASSIGNABLE, name));
        }
        if (IAM_ONLY.contains(name) && !isAdmin(role)) {
            throw refuse("ROLE", role.getPublicId(), cible,
                    String.format(ErrorMessages.IAM_PERMISSION_ADMIN_ONLY, name, role.getName()));
        }
        if (isAdmin(role) && !ADMIN_PERMISSIONS.contains(name)) {
            throw refuse("ROLE", role.getPublicId(), cible, String.format(ErrorMessages.ADMIN_ROLE_BUSINESS_PERMISSION, name));
        }
    }

    /** Un compte ne cumule pas, par l'ensemble de ses rôles, deux permissions incompatibles. */
    public void assertSeparationOfDuties(Collection<Role> roles) {
        check(roles, null, null);
    }

    /** Idem, en supposant que {@code changed} détient en plus la permission {@code added} (rien n'est modifié). */
    public void assertSeparationOfDuties(Collection<Role> roles, Role changed, Permission added) {
        check(roles, changed, added);
    }

    private BusinessException refuse(String entityType, String entityId, String cible, String message) {
        refusAuditRecorder.gardeFouRefuse(entityType, entityId, cible, message);
        return new BusinessException(message);
    }

    private void check(Collection<Role> roles, Role changed, Permission added) {
        Map<String, String> holders = new HashMap<>();
        for (Role role : roles) {
            role.getPermissions().forEach(p -> holders.putIfAbsent(p.getName(), role.getName().name()));
            if (changed != null && changed.getPublicId().equals(role.getPublicId())) {
                holders.putIfAbsent(added.getName(), role.getName().name());
            }
        }
        for (String[] pair : INCOMPATIBLE_PAIRS) {
            if (holders.containsKey(pair[0]) && holders.containsKey(pair[1])) {
                String cible = "rôles " + roles.stream().map(r -> r.getName().name())
                        .collect(java.util.stream.Collectors.joining(", "));
                throw refuse("ROLE", changed != null ? changed.getPublicId() : null, cible,
                        String.format(ErrorMessages.SEPARATION_OF_DUTIES,
                                pair[0], holders.get(pair[0]), pair[1], holders.get(pair[1])));
            }
        }
    }

    private static boolean isAdmin(Role role) {
        return role.getName() == RoleName.ADMIN;
    }

    private static boolean isAuditor(Role role) {
        return role != null && role.getName() == RoleName.AUDITOR;
    }
}
