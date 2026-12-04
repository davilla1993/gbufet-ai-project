package com.dgtcp.gbufet_backend.iam.controller;

import com.dgtcp.gbufet_backend.iam.dto.UserCreateDTO;
import com.dgtcp.gbufet_backend.iam.dto.UserDTO;
import com.dgtcp.gbufet_backend.iam.dto.UserFilter;
import com.dgtcp.gbufet_backend.iam.dto.UserUpdateDTO;
import com.dgtcp.gbufet_backend.iam.service.UserService;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    /** Taille de page maximale de la liste : un client ne peut pas réclamer toute la table d'un coup. */
    private static final int MAX_PAGE_SIZE = 100;

    private final UserService userService;

    @GetMapping
    @PreAuthorize("hasAuthority('user:read')")
    public ResponseEntity<Page<UserDTO>> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String rolePublicId,
            @RequestParam(required = false) String directionPublicId,
            @RequestParam(required = false) UserFilter.Etat etat,
            @PageableDefault(size = 20, sort = {"lastName", "firstName"}) Pageable pageable) {
        UserFilter filter = new UserFilter(search, rolePublicId, directionPublicId, etat);
        Pageable bounded = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE), pageable.getSort());
        return ResponseEntity.ok(userService.getAllUsers(filter, bounded));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('user:write')")
    public ResponseEntity<UserDTO> create(@Valid @RequestBody UserCreateDTO dto) {
        return new ResponseEntity<>(userService.createUser(dto), HttpStatus.CREATED);
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasAuthority('user:write')")
    public ResponseEntity<UserDTO> update(@PathVariable String publicId, @Valid @RequestBody UserUpdateDTO dto) {
        return ResponseEntity.ok(userService.updateUser(publicId, dto));
    }

    @PatchMapping("/{publicId}/toggle-status")
    @PreAuthorize("hasAuthority('user:write')")
    public ResponseEntity<Void> toggleStatus(@PathVariable String publicId) {
        userService.toggleUserStatus(publicId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{publicId}/unlock")
    @PreAuthorize("hasAuthority('user:write')")
    public ResponseEntity<Void> unlock(@PathVariable String publicId) {
        userService.unlockUser(publicId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{publicId}/reset-password")
    @PreAuthorize("hasAuthority('user:write')")
    public ResponseEntity<java.util.Map<String, String>> resetPassword(@PathVariable String publicId) {
        String sentTo = userService.resetPassword(publicId);
        return ResponseEntity.ok(java.util.Map.of("sentTo", sentTo));
    }
}
