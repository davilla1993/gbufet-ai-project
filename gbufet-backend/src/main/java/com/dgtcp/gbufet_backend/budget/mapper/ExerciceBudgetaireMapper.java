package com.dgtcp.gbufet_backend.budget.mapper;
import com.dgtcp.gbufet_backend.budget.dto.ExerciceBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;

import org.springframework.stereotype.Component;

@Component
public class ExerciceBudgetaireMapper {

    public ExerciceBudgetaireDTO toDto(ExerciceBudgetaire entity) {
        if (entity == null) return null;
        return ExerciceBudgetaireDTO.builder()
                .publicId(entity.getPublicId())
                .annee(entity.getAnnee())
                .libelle(entity.getLibelle())
                .statut(entity.getStatut())
                .dateOuverture(entity.getDateOuverture())
                .dateCloture(entity.getDateCloture())
                .referencePublicId(entity.getExerciceReference() != null ? entity.getExerciceReference().getPublicId() : null)
                .saisieOuverte(entity.isSaisieOuverte())
                .build();
    }

    public ExerciceBudgetaire toEntity(ExerciceBudgetaireDTO dto) {
        if (dto == null) return null;
        ExerciceBudgetaire entity = new ExerciceBudgetaire();
        entity.setAnnee(dto.getAnnee());
        entity.setLibelle(dto.getLibelle());
        entity.setStatut(dto.getStatut());
        entity.setDateOuverture(dto.getDateOuverture());
        entity.setDateCloture(dto.getDateCloture());
        return entity;
    }
}


