package com.dgtcp.gbufet_backend.budget.controller;
import jakarta.validation.Valid;
import com.dgtcp.gbufet_backend.budget.dto.ExerciceBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.service.ExerciceBudgetaireService;

import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

@RestController
@RequestMapping("/api/exercices")
@RequiredArgsConstructor
public class ExerciceBudgetaireController {

    private final ExerciceBudgetaireService exerciceService;

    @GetMapping
    @PreAuthorize("hasAuthority('exercice:read')")
    public ResponseEntity<Page<ExerciceBudgetaireDTO>> getAll(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(exerciceService.getAll(pageable));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('exercice:display')")
    public ResponseEntity<ExerciceBudgetaireDTO> create(@Valid @RequestBody ExerciceBudgetaireDTO dto) {
        return new ResponseEntity<>(exerciceService.create(dto), HttpStatus.CREATED);
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasAuthority('exercice:display')")
    public ResponseEntity<ExerciceBudgetaireDTO> update(@PathVariable String publicId, @Valid @RequestBody ExerciceBudgetaireDTO dto) {
        return ResponseEntity.ok(exerciceService.updateExercice(publicId, dto));
    }

    @PatchMapping("/{publicId}/saisie")
    @PreAuthorize("hasAuthority('saisie:controle')")
    public ResponseEntity<ExerciceBudgetaireDTO> toggleSaisie(@PathVariable String publicId, @RequestBody Map<String, Boolean> body) {
        Boolean ouvert = body.get("ouvert");
        if (ouvert == null) {
            throw new BusinessException(ErrorMessages.SAISIE_ETAT_REQUIS);
        }
        return ResponseEntity.ok(exerciceService.toggleSaisie(publicId, ouvert));
    }

    /** Clôture définitive de l'exercice par l'OD, une fois les deux visas posés et tous les dossiers terminés. */
    @PatchMapping("/{publicId}/cloturer")
    @PreAuthorize("hasAuthority('exercice:display')")
    public ResponseEntity<ExerciceBudgetaireDTO> cloturer(@PathVariable String publicId) {
        return ResponseEntity.ok(exerciceService.cloturerExercice(publicId));
    }
}


