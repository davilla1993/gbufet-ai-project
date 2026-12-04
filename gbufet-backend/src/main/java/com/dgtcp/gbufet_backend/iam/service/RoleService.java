package com.dgtcp.gbufet_backend.iam.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.iam.dto.RoleDTO;
import com.dgtcp.gbufet_backend.iam.mapper.RoleMapper;
import com.dgtcp.gbufet_backend.iam.model.Permission;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.repository.PermissionRepository;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.RoleRepository;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RoleMapper roleMapper;
    private final AuditService auditService;
    private final AdminSafeguards adminSafeguards;
    private final UserRepository userRepository;
    private final RowLocker rowLocker;

    @Transactional(readOnly = true)
    public List<RoleDTO> getAll() {
        return roleRepository.findAll().stream()
                .map(roleMapper::toDto)
                .collect(Collectors.toList());
    }

    public void toggleRoleStatus(String publicId) {
        Role role = roleRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        adminSafeguards.assertRoleEditable(role);
        adminSafeguards.assertNotAdminDeactivation(role);

        boolean newStatus = !role.getActive();
        role.setActive(newStatus);
        roleRepository.save(role);

        String action = newStatus ? "ACTIVATION" : "DÉSACTIVATION";
        auditService.logAction("UPDATE_STATUS", "ROLE", publicId, action + " du rôle: " + role.getName(), AuditLog.ActionStatus.SUCCESS);
    }

    public void addPermissionToRole(String rolePublicId, String permissionPublicId) {
        Role role = roleRepository.findByPublicId(rolePublicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        // Verrou du rôle puis des comptes qui le détiennent (ordre stable) : un changement de rôle
        // concurrent ne peut pas contourner le non-cumul.
        rowLocker.lock(role);

        Permission permission = permissionRepository.findByPublicId(permissionPublicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        adminSafeguards.assertRoleEditable(role);
        adminSafeguards.assertPermissionAllowed(role, permission);

        adminSafeguards.assertSeparationOfDuties(List.of(role), role, permission);
        for (User holder : userRepository.findHoldersOfRole(role)) {
            rowLocker.lock(holder);
            List<Role> roles = new ArrayList<>();
            roles.add(holder.getRole());
            roles.addAll(holder.getAdditionalRoles());
            adminSafeguards.assertSeparationOfDuties(roles, role, permission);
        }

        role.getPermissions().add(permission);
        roleRepository.save(role);

        auditService.logAction("ADD_PERMISSION", "ROLE", rolePublicId, "Ajout de la permission " + permission.getName() + " au rôle " + role.getName(), AuditLog.ActionStatus.SUCCESS);
    }

    public void removePermissionFromRole(String rolePublicId, String permissionPublicId) {
        Role role = roleRepository.findByPublicId(rolePublicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

        Permission permission = permissionRepository.findByPublicId(permissionPublicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        adminSafeguards.assertRoleEditable(role);
        adminSafeguards.assertPermissionRemovable(role, permission);

        role.getPermissions().remove(permission);
        roleRepository.save(role);

        auditService.logAction("REMOVE_PERMISSION", "ROLE", rolePublicId, "Retrait de la permission " + permission.getName() + " du rôle " + role.getName(), AuditLog.ActionStatus.SUCCESS);
    }
}


