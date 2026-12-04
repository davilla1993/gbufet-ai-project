package com.dgtcp.gbufet_backend.organisation.controller;
import jakarta.validation.Valid;
import com.dgtcp.gbufet_backend.organisation.dto.DirectionDTO;
import com.dgtcp.gbufet_backend.organisation.model.Direction;
import com.dgtcp.gbufet_backend.organisation.service.DirectionService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/directions")
@RequiredArgsConstructor
public class DirectionController {

    private final DirectionService directionService;

    @GetMapping
    @PreAuthorize("hasAuthority('direction:read')")
    public ResponseEntity<List<DirectionDTO>> getAll() {
        return ResponseEntity.ok(directionService.getAllDirections());
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasAuthority('direction:read')")
    public ResponseEntity<DirectionDTO> getOne(@PathVariable String publicId) {
        return ResponseEntity.ok(directionService.getDirectionByPublicId(publicId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('direction:write')")
    public ResponseEntity<DirectionDTO> create(@Valid @RequestBody DirectionDTO dto) {
        return new ResponseEntity<>(directionService.createDirection(dto), HttpStatus.CREATED);
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasAuthority('direction:write')")
    public ResponseEntity<DirectionDTO> update(@PathVariable String publicId, @Valid @RequestBody DirectionDTO dto) {
        return ResponseEntity.ok(directionService.updateDirection(publicId, dto));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasAuthority('direction:write')")
    public ResponseEntity<Void> delete(@PathVariable String publicId) {
        directionService.deleteDirection(publicId);
        return ResponseEntity.noContent().build();
    }
}


