package com.dgtcp.gbufet_backend.budget.mapper;

import com.dgtcp.gbufet_backend.budget.dto.AmenagementBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.model.AmenagementBudgetaire;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AmenagementBudgetaireMapper {

    private final LigneBudgetaireMapper ligneMapper;

    public AmenagementBudgetaireDTO toDto(AmenagementBudgetaire entity) {
        if (entity == null) return null;
        return AmenagementBudgetaireDTO.builder()
                .publicId(entity.getPublicId())
                .type(entity.getType())
                .statut(entity.getStatut())
                .montant(entity.getMontant())
                .nouvelleQuantiteSource(entity.getNouvelleQuantiteSource())
                .nouvelleQuantiteCible(entity.getNouvelleQuantiteCible())
                .motifRejet(entity.getMotifRejet())
                .sourceLigne(ligneMapper.toDto(entity.getSourceLigne()))
                .cibleLigne(ligneMapper.toDto(entity.getCibleLigne()))
                .exercicePublicId(entity.getExercice().getPublicId())
                .soumisParNom(entity.getSoumisParNom())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}