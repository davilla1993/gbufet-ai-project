package com.dgtcp.gbufet_backend.iam.controller;
import com.dgtcp.gbufet_backend.iam.dto.RoleDTO;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.service.RoleService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @GetMapping
    @PreAuthorize("hasAuthority('role:read')")
    public ResponseEntity<List<RoleDTO>> getAll() {
        return ResponseEntity.ok(roleService.getAll());
    }

    @PatchMapping("/{publicId}/toggle-status")
    @PreAuthorize("hasAuthority('role:write')")
    public ResponseEntity<Void> toggleStatus(@PathVariable String publicId) {
        roleService.toggleRoleStatus(publicId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{publicId}/permissions/{permissionPublicId}")
    @PreAuthorize("hasAuthority('role:write')")
    public ResponseEntity<Void> addPermission(@PathVariable String publicId, @PathVariable String permissionPublicId) {
        roleService.addPermissionToRole(publicId, permissionPublicId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{publicId}/permissions/{permissionPublicId}")
    @PreAuthorize("hasAuthority('role:write')")
    public ResponseEntity<Void> removePermission(@PathVariable String publicId, @PathVariable String permissionPublicId) {
        roleService.removePermissionFromRole(publicId, permissionPublicId);
        return ResponseEntity.ok().build();
    }
}


