package com.dgtcp.gbufet_backend.budget.controller;
import jakarta.validation.Valid;
import com.dgtcp.gbufet_backend.budget.dto.ChangementStatutDTO;
import com.dgtcp.gbufet_backend.budget.dto.LigneBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.dto.LigneHistoriqueDTO;
import com.dgtcp.gbufet_backend.budget.service.LigneHistoriqueService;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.service.CorrectionRejetService;
import com.dgtcp.gbufet_backend.budget.service.LigneBudgetaireService;
import com.dgtcp.gbufet_backend.budget.service.LigneCircuitService;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/lignes-budgetaires")
@RequiredArgsConstructor
public class LigneBudgetaireController {

    private final LigneBudgetaireService ligneBudgetaireService;
    private final LigneCircuitService ligneCircuitService;
    private final CorrectionRejetService correctionRejetService;
    private final LigneHistoriqueService ligneHistoriqueService;

    @GetMapping("/exercice/{exercicePublicId}")
    @PreAuthorize("hasAuthority('ligne:read')")
    public ResponseEntity<Page<LigneBudgetaireDTO>> getByExercice(
            @PathVariable String exercicePublicId, 
            @RequestParam(required = false) String directionPublicId,
            @org.springframework.data.web.PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ligneBudgetaireService.getByExercice(exercicePublicId, pageable, directionPublicId));
    }

    /** Historique de la ligne (élaboration), dans l'ordre chronologique. */
    @GetMapping("/{publicId}/historique")
    @PreAuthorize("hasAuthority('ligne:historique')")
    public ResponseEntity<List<LigneHistoriqueDTO>> getHistorique(@PathVariable String publicId) {
        return ResponseEntity.ok(ligneHistoriqueService.consulter(publicId));
    }

    /** Correction d'une ligne rejetée : nouvelle ligne au statut D1, liée à la ligne d'origine. */
    @PostMapping("/{publicId}/correction")
    @PreAuthorize("hasAuthority('budget:corriger-rejet')")
    public ResponseEntity<LigneBudgetaireDTO> corrigerRejet(@PathVariable String publicId,
                                                            @Valid @RequestBody LigneBudgetaireDTO dto) {
        return new ResponseEntity<>(correctionRejetService.corrigerRejet(publicId, dto), HttpStatus.CREATED);
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasAuthority('budget:create')")
    public ResponseEntity<List<LigneBudgetaireDTO>> createBulk(@RequestBody List<@Valid LigneBudgetaireDTO> dtos) {
        return new ResponseEntity<>(ligneBudgetaireService.createBulk(dtos), HttpStatus.CREATED);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('budget:create')")
    public ResponseEntity<LigneBudgetaireDTO> create(@Valid @RequestBody LigneBudgetaireDTO dto) {
        return new ResponseEntity<>(ligneBudgetaireService.create(dto), HttpStatus.CREATED);
    }

    @PatchMapping("/{publicId}/statut")
    @PreAuthorize("hasAnyAuthority('budget:submit', 'budget:validate', 'budget:adopt')")
    public ResponseEntity<Void> changerStatut(
            @PathVariable String publicId,
            @Valid @RequestBody ChangementStatutDTO body) {
        ligneCircuitService.changerStatut(publicId, body.statut(), body.motif());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasAuthority('budget:create')")
    public ResponseEntity<Void> delete(@PathVariable String publicId) {
        ligneBudgetaireService.delete(publicId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/bulk-statut")
    @PreAuthorize("hasAnyAuthority('budget:submit', 'budget:validate', 'budget:adopt')")
    public ResponseEntity<Void> bulkChangerStatut(@RequestBody List<String> publicIds, @RequestParam String statut) {
        ligneCircuitService.bulkChangerStatut(publicIds, statut);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasAuthority('budget:create')")
    public ResponseEntity<LigneBudgetaireDTO> update(@PathVariable String publicId, @Valid @RequestBody LigneBudgetaireDTO dto) {
        return ResponseEntity.ok(ligneBudgetaireService.update(publicId, dto));
    }

    @GetMapping("/sum-annuelle")
    @PreAuthorize("hasAuthority('ligne:read')")
    public ResponseEntity<Long> getSumAnnuelle(
            @RequestParam(required = false) String directionId, 
            @RequestParam String exerciceId,
            @RequestParam List<String> statusCodes) {
        return ResponseEntity.ok(ligneBudgetaireService.getSumAnnuelle(directionId, exerciceId, statusCodes));
    }

    @GetMapping("/sum-trimestre")
    @PreAuthorize("hasAuthority('ligne:read')")
    public ResponseEntity<Long> getSumTrimestre(
            @RequestParam(required = false) String directionId, 
            @RequestParam String exerciceId, 
            @RequestParam(required = false) String trimestreId,
            @RequestParam List<String> statusCodes) {
        return ResponseEntity.ok(ligneBudgetaireService.getSumTrimestre(directionId, exerciceId, trimestreId, statusCodes));
    }
}


