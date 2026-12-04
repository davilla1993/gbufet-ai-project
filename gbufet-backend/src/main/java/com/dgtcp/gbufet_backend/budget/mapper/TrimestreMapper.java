package com.dgtcp.gbufet_backend.budget.mapper;
import com.dgtcp.gbufet_backend.budget.dto.TrimestreDTO;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;

import org.springframework.stereotype.Component;

@Component
public class TrimestreMapper {

    public TrimestreDTO toDto(Trimestre entity) {
        if (entity == null) return null;
        return TrimestreDTO.builder()
                .publicId(entity.getPublicId())
                .libelle(entity.getLibelle())
                .annee(entity.getAnnee())
                .statut(entity.getStatut() != null ? entity.getStatut().name() : "INACTIF")
                .build();
    }

    public Trimestre toEntity(TrimestreDTO dto) {
        if (dto == null) return null;
        Trimestre entity = new Trimestre();
        entity.setLibelle(dto.getLibelle());
        entity.setAnnee(dto.getAnnee());
        return entity;
    }
}


