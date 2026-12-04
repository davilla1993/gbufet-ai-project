package com.dgtcp.gbufet_backend.prestataire.controller;
import jakarta.validation.Valid;
import com.dgtcp.gbufet_backend.prestataire.dto.PrestaireDTO;
import com.dgtcp.gbufet_backend.prestataire.model.Prestataire;
import com.dgtcp.gbufet_backend.prestataire.service.PrestaireService;

import lombok.RequiredArgsConstructor;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/prestataires")
@RequiredArgsConstructor
public class PrestaireController {

    private final PrestaireService prestaireService;

    @GetMapping
    @PreAuthorize("hasAuthority('prestataire:read')")
    public ResponseEntity<Page<PrestaireDTO>> getAll(@org.springframework.data.web.PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(prestaireService.getAll(pageable));
    }

    /** Prestataires proposables sur un nouveau dossier (actifs, non supprimés), triés par nom. */
    @GetMapping("/actifs")
    @PreAuthorize("hasAuthority('prestataire:read')")
    public ResponseEntity<List<PrestaireDTO>> getActifs() {
        return ResponseEntity.ok(prestaireService.getActifs());
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasAuthority('prestataire:read')")
    public ResponseEntity<PrestaireDTO> getOne(@PathVariable String publicId) {
        return ResponseEntity.ok(prestaireService.getByPublicId(publicId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('prestataire:write')")
    public ResponseEntity<PrestaireDTO> create(@Valid @RequestBody PrestaireDTO dto) {
        return new ResponseEntity<>(prestaireService.create(dto), HttpStatus.CREATED);
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasAuthority('prestataire:write')")
    public ResponseEntity<Void> delete(@PathVariable String publicId) {
        prestaireService.delete(publicId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasAuthority('prestataire:write')")
    public ResponseEntity<PrestaireDTO> update(@PathVariable String publicId, @Valid @RequestBody PrestaireDTO dto) {
        return ResponseEntity.ok(prestaireService.updatePrestataire(publicId, dto));
    }
}


