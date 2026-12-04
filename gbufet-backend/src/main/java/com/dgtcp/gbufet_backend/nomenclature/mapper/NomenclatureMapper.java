package com.dgtcp.gbufet_backend.nomenclature.mapper;
import com.dgtcp.gbufet_backend.nomenclature.dto.NomenclatureDTO;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;

import org.springframework.stereotype.Component;

@Component
public class NomenclatureMapper {

    public NomenclatureDTO toDto(Nomenclature entity) {
        if (entity == null) return null;
        return NomenclatureDTO.builder()
                .publicId(entity.getPublicId())
                .code(entity.getCode())
                .libelle(entity.getLibelle())
                .niveau(entity.getNiveau())
                .parentPublicId(entity.getParent() != null ? entity.getParent().getPublicId() : null)
                .versionPublicId(entity.getVersion() != null ? entity.getVersion().getPublicId() : null)
                .build();
    }

    public Nomenclature toEntity(NomenclatureDTO dto) {
        if (dto == null) return null;
        Nomenclature entity = new Nomenclature();
        entity.setCode(dto.getCode());
        entity.setLibelle(dto.getLibelle());
        entity.setNiveau(dto.getNiveau());
        return entity;
    }
}


