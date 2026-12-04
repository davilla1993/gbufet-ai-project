package com.dgtcp.gbufet_backend.budget.controller;

import com.dgtcp.gbufet_backend.budget.dto.AmenagementBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.service.AmenagementBudgetaireService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/amenagements")
@RequiredArgsConstructor
public class AmenagementBudgetaireController {

    private final AmenagementBudgetaireService service;

    @PostMapping
    @PreAuthorize("hasAuthority('virement:write')")
    public ResponseEntity<AmenagementBudgetaireDTO> creer(@Valid @RequestBody AmenagementBudgetaireDTO dto) {
        return new ResponseEntity<>(service.creer(dto), HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('amenagement:read')")
    public ResponseEntity<Page<AmenagementBudgetaireDTO>> getAll(
            @RequestParam String exercicePublicId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String statut,
            @PageableDefault(size = 50) Pageable pageable) {
        return ResponseEntity.ok(service.getAll(exercicePublicId, type, statut, pageable));
    }

    @PatchMapping("/{publicId}/approuver")
    @PreAuthorize("hasAuthority('amenagement:validate')")
    public ResponseEntity<Void> approuver(@PathVariable String publicId) {
        service.approuver(publicId);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{publicId}/rejeter")
    @PreAuthorize("hasAuthority('amenagement:validate')")
    public ResponseEntity<Void> rejeter(
            @PathVariable String publicId,
            @RequestBody Map<String, String> body) {
        service.rejeter(publicId, body.get("motif"));
        return ResponseEntity.ok().build();
    }
}