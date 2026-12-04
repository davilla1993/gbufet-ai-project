package com.dgtcp.gbufet_backend.compte.controller;
import com.dgtcp.gbufet_backend.compte.dto.CompteReserveDTO;
import com.dgtcp.gbufet_backend.compte.dto.OperationCompteDTO;
import com.dgtcp.gbufet_backend.compte.dto.RejetOperationsDTO;
import com.dgtcp.gbufet_backend.compte.model.TypeOperation;
import com.dgtcp.gbufet_backend.compte.service.CompteReserveService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/compte-reserve")
@RequiredArgsConstructor
public class CompteReserveController {

    private final CompteReserveService service;

    /** Récupère (ou initialise) le compte de l'exercice */
    @GetMapping("/{exerciceId}")
    @PreAuthorize("hasAuthority('compte:read')")
    public ResponseEntity<CompteReserveDTO> getCompte(@PathVariable String exerciceId) {
        return ResponseEntity.ok(service.getByExercice(exerciceId));
    }

    /** Relevé paginé des opérations */
    @GetMapping("/{exerciceId}/releve")
    @PreAuthorize("hasAuthority('compte:read')")
    public ResponseEntity<Page<OperationCompteDTO>> getReleve(
            @PathVariable String exerciceId, 
            @RequestParam(required = false) String statutCode,
            @org.springframework.data.web.PageableDefault(size = 20, sort = {"dateOperation", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(service.getReleve(exerciceId, statutCode, pageable));
    }

    /** Historique avec filtres */
    @GetMapping("/{exerciceId}/historique")
    @PreAuthorize("hasAuthority('compte:read')")
    public ResponseEntity<Page<OperationCompteDTO>> getHistorique(
            @PathVariable String exerciceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin,
            @RequestParam(required = false) TypeOperation type,
            @RequestParam(required = false) String statutCode,
            @org.springframework.data.web.PageableDefault(size = 20, sort = {"dateOperation", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(service.getHistorique(exerciceId, dateDebut, dateFin, type, statutCode, pageable));
    }

    /** Enregistrer une nouvelle opération (Brouillon) */
    @PostMapping("/{exerciceId}/operations")
    @PreAuthorize("hasAuthority('compte:write')")
    public ResponseEntity<OperationCompteDTO> creerOperation(
            @PathVariable String exerciceId,
            @Valid @RequestBody OperationCompteDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.creerOperation(exerciceId, dto));
    }

    /** Modifier une opération en brouillon */
    @PutMapping("/operations/{publicId}")
    @PreAuthorize("hasAuthority('compte:write')")
    public ResponseEntity<OperationCompteDTO> modifierOperation(
            @PathVariable String publicId,
            @Valid @RequestBody OperationCompteDTO dto) {
        return ResponseEntity.ok(service.modifierOperation(publicId, dto));
    }

    /** Supprimer une opération en brouillon */
    @DeleteMapping("/operations/{publicId}")
    @PreAuthorize("hasAuthority('compte:write')")
    public ResponseEntity<Void> supprimerOperation(@PathVariable String publicId) {
        service.supprimerOperation(publicId);
        return ResponseEntity.noContent().build();
    }

    /** Soumettre des opérations en brouillon (CDCF : FR1 -> FR2) */
    @PostMapping("/operations/submit")
    @PreAuthorize("hasAuthority('compte:submit')")
    public ResponseEntity<Void> soumettreOperations(@RequestBody List<String> publicIds) {
        service.soumettreOperations(publicIds);
        return ResponseEntity.ok().build();
    }

    /** Valider des opérations (TGE : FR2 -> FR3A) */
    @PostMapping("/operations/validate")
    @PreAuthorize("hasAuthority('compte:validate')")
    public ResponseEntity<Void> validerOperations(@RequestBody List<String> publicIds) {
        service.validerOperations(publicIds);
        return ResponseEntity.ok().build();
    }

    /** Rejeter des opérations (TGE : FR2 -> FR3B) */
    @PostMapping("/operations/reject")
    @PreAuthorize("hasAuthority('compte:validate')")
    public ResponseEntity<Void> rejeterOperations(
            @RequestBody RejetOperationsDTO corps) {
        service.rejeterOperations(corps.publicIds(), corps.motif());
        return ResponseEntity.ok().build();
    }
}


