package com.dgtcp.gbufet_backend.liquidation.controller;
import jakarta.validation.Valid;
import com.dgtcp.gbufet_backend.liquidation.dto.LiquidationDTO;
import com.dgtcp.gbufet_backend.liquidation.model.Liquidation;
import com.dgtcp.gbufet_backend.liquidation.service.LiquidationService;
import com.dgtcp.gbufet_backend.shared.dto.MotifDTO;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@RestController
@RequestMapping("/api/liquidations")
@RequiredArgsConstructor
public class LiquidationController {

    private final LiquidationService liquidationService;

    @GetMapping
    @PreAuthorize("hasAuthority('liquidation:read')")
    public ResponseEntity<Page<LiquidationDTO>> getAll(
            @RequestParam(required = false) String exerciceId,
            // Un ou plusieurs codes séparés par des virgules (ex. statut=C1,C2)
            @RequestParam(required = false) List<String> statut,
            @RequestParam(required = false) String directionId,
            @RequestParam(required = false) Integer trimestre,
            // Texte libre : référence, objet, prestataire, nature de la dépense ou code de la ligne
            @RequestParam(required = false) String recherche,
            @org.springframework.data.web.PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(liquidationService.getAll(exerciceId, statut, directionId, trimestre, recherche, pageable));
    }

    @GetMapping("/ligne/{lignePublicId}")
    @PreAuthorize("hasAuthority('liquidation:read')")
    public ResponseEntity<List<LiquidationDTO>> getByLigne(@PathVariable String lignePublicId) {
        return ResponseEntity.ok(liquidationService.getByLigne(lignePublicId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('liquidation:write')")
    public ResponseEntity<LiquidationDTO> create(@Valid @RequestBody LiquidationDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(liquidationService.create(dto));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasAuthority('liquidation:write')")
    public ResponseEntity<LiquidationDTO> update(@PathVariable String publicId, @Valid @RequestBody LiquidationDTO dto) {
        return ResponseEntity.ok(liquidationService.update(publicId, dto));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasAuthority('liquidation:write')")
    public ResponseEntity<Void> delete(@PathVariable String publicId) {
        liquidationService.delete(publicId);
        return ResponseEntity.noContent().build();
    }

    /** Liquidations en attente d'autorisation de dépassement du solde du compte de réserve (C4T). */
    @GetMapping("/depassements")
    @PreAuthorize("hasAuthority('compte:overdraft')")
    public ResponseEntity<List<LiquidationDTO>> getDemandesDepassement(
            @RequestParam(required = false) String exerciceId) {
        return ResponseEntity.ok(liquidationService.getDemandesDepassement(exerciceId));
    }

    /** Dépassements refusés par le TGE (C4R) : trace de ses décisions dans l'écran du compte. */
    @GetMapping("/depassements/refuses")
    @PreAuthorize("hasAuthority('compte:overdraft')")
    public ResponseEntity<List<LiquidationDTO>> getDepassementsRefuses(
            @RequestParam(required = false) String exerciceId) {
        return ResponseEntity.ok(liquidationService.getDepassementsRefuses(exerciceId));
    }

    @PatchMapping("/{publicId}/statut")
    @PreAuthorize("hasAnyAuthority('liquidation:submit', 'liquidation:validate', 'liquidation:approve', 'compte:overdraft')")
    public ResponseEntity<LiquidationDTO> changerStatut(
            @PathVariable String publicId,
            @RequestParam String statut,
            @RequestBody(required = false) MotifDTO corps) {
        return ResponseEntity.ok(liquidationService.changerStatut(publicId, statut, corps != null ? corps.motif() : null));
    }

    @PatchMapping("/bulk-statut")
    @PreAuthorize("hasAnyAuthority('liquidation:submit', 'liquidation:validate', 'liquidation:approve')")
    public ResponseEntity<List<LiquidationDTO>> bulkChangerStatut(
            @RequestParam String statut,
            @RequestBody List<String> ids) {
        return ResponseEntity.ok(liquidationService.bulkChangerStatut(ids, statut));
    }
}


