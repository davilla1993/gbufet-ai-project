package com.dgtcp.gbufet_backend.iam.controller;
import com.dgtcp.gbufet_backend.iam.dto.PermissionDTO;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.service.PermissionService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService service;

    @GetMapping
    @PreAuthorize("hasAuthority('role:read')")
    public ResponseEntity<List<PermissionDTO>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }
}


