package com.dgtcp.gbufet_backend.nomenclature.controller;
import jakarta.validation.Valid;
import com.dgtcp.gbufet_backend.nomenclature.dto.NomenclatureVersionDTO;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.nomenclature.service.NomenclatureVersionService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/nomenclature-versions")
@RequiredArgsConstructor
public class NomenclatureVersionController {

    private final NomenclatureVersionService service;

    @GetMapping
    @PreAuthorize("hasAuthority('nomenclature:read')")
    public ResponseEntity<List<NomenclatureVersionDTO>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('nomenclature:read')")
    public ResponseEntity<NomenclatureVersionDTO> getActive() {
        return ResponseEntity.ok(service.getActive());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('nomenclature:write')")
    public ResponseEntity<NomenclatureVersionDTO> create(@Valid @RequestBody NomenclatureVersionDTO dto) {
        return new ResponseEntity<>(service.create(dto), HttpStatus.CREATED);
    }

    @PostMapping("/{publicId}/duplicate")
    @PreAuthorize("hasAuthority('nomenclature:write')")
    public ResponseEntity<NomenclatureVersionDTO> duplicate(
            @PathVariable String publicId,
            @Valid @RequestBody NomenclatureVersionDTO dto) {
        return new ResponseEntity<>(service.duplicate(publicId, dto), HttpStatus.CREATED);
    }

    @PatchMapping("/{publicId}/activate")
    @PreAuthorize("hasAuthority('nomenclature:write')")
    public ResponseEntity<NomenclatureVersionDTO> activate(@PathVariable String publicId) {
        return ResponseEntity.ok(service.activate(publicId));
    }
}


