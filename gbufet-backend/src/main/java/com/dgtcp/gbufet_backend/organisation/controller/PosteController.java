package com.dgtcp.gbufet_backend.organisation.controller;
import jakarta.validation.Valid;
import com.dgtcp.gbufet_backend.organisation.dto.PosteDTO;
import com.dgtcp.gbufet_backend.organisation.model.Poste;
import com.dgtcp.gbufet_backend.organisation.service.PosteService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/postes")
@RequiredArgsConstructor
public class PosteController {

    private final PosteService posteService;

    @GetMapping
    @PreAuthorize("hasAuthority('poste:read')")
    public ResponseEntity<List<PosteDTO>> getAll() {
        return ResponseEntity.ok(posteService.getAllPostes());
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasAuthority('poste:read')")
    public ResponseEntity<PosteDTO> getOne(@PathVariable String publicId) {
        return ResponseEntity.ok(posteService.getPosteByPublicId(publicId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('poste:write')")
    public ResponseEntity<PosteDTO> create(@Valid @RequestBody PosteDTO dto) {
        return new ResponseEntity<>(posteService.createPoste(dto), HttpStatus.CREATED);
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasAuthority('poste:write')")
    public ResponseEntity<PosteDTO> update(@PathVariable String publicId, @Valid @RequestBody PosteDTO dto) {
        return ResponseEntity.ok(posteService.updatePoste(publicId, dto));
    }
}


