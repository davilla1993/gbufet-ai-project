package com.dgtcp.gbufet_backend.cloture.controller;

import com.dgtcp.gbufet_backend.cloture.dto.EtatClotureDTO;
import com.dgtcp.gbufet_backend.cloture.enums.NatureVisa;
import com.dgtcp.gbufet_backend.cloture.service.ClotureService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Clôtures à plusieurs visas. Le CDFM vise un trimestre ; le CDFM (budget) et le TGE (compte) visent
 * l'exercice. Les clôtures elles-mêmes sont sur {@code /api/trimestres} et {@code /api/exercices}.
 */
@RestController
@RequestMapping("/api/clotures")
@RequiredArgsConstructor
public class ClotureController {

    private final ClotureService clotureService;

    @GetMapping("/exercices/{exercicePublicId}")
    @PreAuthorize("hasAuthority('cloture:read')")
    public ResponseEntity<EtatClotureDTO> etat(@PathVariable String exercicePublicId) {
        return ResponseEntity.ok(clotureService.etat(exercicePublicId));
    }

    @PostMapping("/trimestres/{trimestrePublicId}/visa")
    @PreAuthorize("hasAuthority('cloture:visa-budget')")
    public ResponseEntity<Void> viserTrimestre(@PathVariable String trimestrePublicId) {
        clotureService.viserTrimestre(trimestrePublicId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/trimestres/{trimestrePublicId}/visa")
    @PreAuthorize("hasAuthority('cloture:visa-budget')")
    public ResponseEntity<Void> retirerVisaTrimestre(@PathVariable String trimestrePublicId) {
        clotureService.retirerVisaTrimestre(trimestrePublicId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/exercices/{exercicePublicId}/visa-budget")
    @PreAuthorize("hasAuthority('cloture:visa-budget')")
    public ResponseEntity<Void> viserExerciceBudget(@PathVariable String exercicePublicId) {
        clotureService.viserExercice(exercicePublicId, NatureVisa.BUDGET);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/exercices/{exercicePublicId}/visa-budget")
    @PreAuthorize("hasAuthority('cloture:visa-budget')")
    public ResponseEntity<Void> retirerVisaExerciceBudget(@PathVariable String exercicePublicId) {
        clotureService.retirerVisaExercice(exercicePublicId, NatureVisa.BUDGET);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/exercices/{exercicePublicId}/visa-compte")
    @PreAuthorize("hasAuthority('cloture:visa-compte')")
    public ResponseEntity<Void> viserExerciceCompte(@PathVariable String exercicePublicId) {
        clotureService.viserExercice(exercicePublicId, NatureVisa.COMPTE);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/exercices/{exercicePublicId}/visa-compte")
    @PreAuthorize("hasAuthority('cloture:visa-compte')")
    public ResponseEntity<Void> retirerVisaExerciceCompte(@PathVariable String exercicePublicId) {
        clotureService.retirerVisaExercice(exercicePublicId, NatureVisa.COMPTE);
        return ResponseEntity.noContent().build();
    }
}
