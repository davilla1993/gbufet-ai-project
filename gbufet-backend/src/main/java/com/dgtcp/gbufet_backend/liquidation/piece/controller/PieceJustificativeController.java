package com.dgtcp.gbufet_backend.liquidation.piece.controller;

import com.dgtcp.gbufet_backend.liquidation.piece.dto.PieceJustificativeDTO;
import com.dgtcp.gbufet_backend.liquidation.piece.model.TypePiece;
import com.dgtcp.gbufet_backend.liquidation.piece.service.PieceJustificativeService;
import com.dgtcp.gbufet_backend.liquidation.piece.service.PieceJustificativeService.FichierTelecharge;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Pièces justificatives d'une liquidation. Consultation : {@code liquidation:read} ; ajout et retrait
 * (brouillon seulement) : {@code liquidation:write}, comme les autres modifications du brouillon.
 */
@RestController
@RequestMapping("/api/liquidations/{liquidationId}/pieces")
@RequiredArgsConstructor
public class PieceJustificativeController {

    private final PieceJustificativeService service;

    @GetMapping
    @PreAuthorize("hasAuthority('liquidation:read')")
    public List<PieceJustificativeDTO> lister(@PathVariable String liquidationId) {
        return service.lister(liquidationId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('liquidation:write')")
    public ResponseEntity<PieceJustificativeDTO> ajouter(@PathVariable String liquidationId,
                                                         @RequestParam("type") TypePiece type,
                                                         @RequestPart("fichier") MultipartFile fichier) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.ajouter(liquidationId, type, fichier));
    }

    /**
     * Toujours en pièce jointe (jamais affiché dans la page de l'application), type issu du format
     * reconnu à l'enregistrement, sans mise en cache.
     */
    @GetMapping("/{pieceId}/fichier")
    @PreAuthorize("hasAuthority('liquidation:read')")
    public ResponseEntity<InputStreamResource> telecharger(@PathVariable String liquidationId,
                                                           @PathVariable String pieceId) {
        FichierTelecharge fichier = service.telecharger(liquidationId, pieceId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fichier.typeMime()))
                .contentLength(fichier.taille())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(fichier.nom(), StandardCharsets.UTF_8).build().toString())
                .cacheControl(CacheControl.noStore())
                .body(new InputStreamResource(fichier.contenu()));
    }

    @DeleteMapping("/{pieceId}")
    @PreAuthorize("hasAuthority('liquidation:write')")
    public ResponseEntity<Void> retirer(@PathVariable String liquidationId, @PathVariable String pieceId) {
        service.retirer(liquidationId, pieceId);
        return ResponseEntity.noContent().build();
    }
}
