package com.dgtcp.gbufet_backend.nomenclature.controller;
import jakarta.validation.Valid;
import com.dgtcp.gbufet_backend.nomenclature.dto.NomenclatureDTO;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.nomenclature.service.NomenclatureService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/nomenclatures")
@RequiredArgsConstructor
public class NomenclatureController {

    private final NomenclatureService nomenclatureService;

    /** Tous les éléments d'une version (l'arbre complet, sans pagination) */
    @GetMapping("/version/{versionPublicId}")
    @PreAuthorize("hasAuthority('nomenclature:read')")
    public ResponseEntity<List<NomenclatureDTO>> getByVersion(@PathVariable String versionPublicId) {
        return ResponseEntity.ok(nomenclatureService.getByVersion(versionPublicId));
    }

    /** Éléments d'une version filtrés par niveau (ex: niveau 1 = chapitres) */
    @GetMapping("/version/{versionPublicId}/niveau/{niveau}")
    @PreAuthorize("hasAuthority('nomenclature:read')")
    public ResponseEntity<List<NomenclatureDTO>> getByVersionAndNiveau(
            @PathVariable String versionPublicId,
            @PathVariable Integer niveau) {
        return ResponseEntity.ok(nomenclatureService.getByVersionAndNiveau(versionPublicId, niveau));
    }

    /** Chapitres (ou tout niveau) de la version ACTIVE — utilisé par le formulaire Saisie */
    @GetMapping("/active/niveau/{niveau}")
    @PreAuthorize("hasAuthority('nomenclature:read')")
    public ResponseEntity<List<NomenclatureDTO>> getByActiveVersionAndNiveau(@PathVariable Integer niveau) {
        return ResponseEntity.ok(nomenclatureService.getByActiveVersionAndNiveau(niveau));
    }

    /** Un élément (avec son parent) : sert à repositionner la cascade article > paragraphe > ligne */
    @GetMapping("/{publicId}")
    @PreAuthorize("hasAuthority('nomenclature:read')")
    public ResponseEntity<NomenclatureDTO> getOne(@PathVariable String publicId) {
        return ResponseEntity.ok(nomenclatureService.getOne(publicId));
    }

    /** Enfants directs d'un nœud (articles d'un chapitre, paragraphes d'un article) */
    @GetMapping("/{parentPublicId}/children")
    @PreAuthorize("hasAuthority('nomenclature:read')")
    public ResponseEntity<List<NomenclatureDTO>> getChildren(@PathVariable String parentPublicId) {
        return ResponseEntity.ok(nomenclatureService.getChildren(parentPublicId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('nomenclature:write')")
    public ResponseEntity<NomenclatureDTO> create(@Valid @RequestBody NomenclatureDTO dto) {
        return new ResponseEntity<>(nomenclatureService.create(dto), HttpStatus.CREATED);
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasAuthority('nomenclature:write')")
    public ResponseEntity<NomenclatureDTO> update(
            @PathVariable String publicId,
            @Valid @RequestBody NomenclatureDTO dto) {
        return ResponseEntity.ok(nomenclatureService.updateNomenclature(publicId, dto));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasAuthority('nomenclature:write')")
    public ResponseEntity<Void> delete(@PathVariable String publicId) {
        nomenclatureService.delete(publicId);
        return ResponseEntity.noContent().build();
    }
}


