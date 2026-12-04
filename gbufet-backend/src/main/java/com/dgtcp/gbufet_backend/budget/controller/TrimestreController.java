package com.dgtcp.gbufet_backend.budget.controller;
import com.dgtcp.gbufet_backend.budget.dto.TrimestreDTO;
import com.dgtcp.gbufet_backend.budget.service.TrimestreService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trimestres")
@RequiredArgsConstructor
public class TrimestreController {

    private final TrimestreService service;

    /** Référentiel lu par tous les écrans budgétaires (élaboration, liquidations, aménagements, reporting et états). */
    @GetMapping("/annee/{annee}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<TrimestreDTO>> getByAnnee(@PathVariable Integer annee) {
        return ResponseEntity.ok(service.getAllByAnnee(annee));
    }

    @PatchMapping("/{publicId}/ouvrir")
    @PreAuthorize("hasAuthority('trimestre:write')")
    public ResponseEntity<TrimestreDTO> ouvrir(@PathVariable String publicId) {
        return ResponseEntity.ok(service.ouvrir(publicId));
    }

    @PatchMapping("/{publicId}/cloturer")
    @PreAuthorize("hasAuthority('trimestre:write')")
    public ResponseEntity<TrimestreDTO> cloturer(@PathVariable String publicId) {
        return ResponseEntity.ok(service.cloturer(publicId));
    }
}