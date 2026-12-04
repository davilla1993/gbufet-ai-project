package com.dgtcp.gbufet_backend.organisation.mapper;
import com.dgtcp.gbufet_backend.organisation.dto.PosteDTO;
import com.dgtcp.gbufet_backend.organisation.model.Poste;

import org.springframework.stereotype.Component;

@Component
public class PosteMapper {

    public PosteDTO toDto(Poste entity) {
        if (entity == null) return null;
        return PosteDTO.builder()
                .publicId(entity.getPublicId())
                .code(entity.getCode())
                .name(entity.getName())
                .description(entity.getDescription())
                .active(entity.getActive())
                .build();
    }

    public Poste toEntity(PosteDTO dto) {
        if (dto == null) return null;
        Poste entity = new Poste();
        entity.setCode(dto.getCode());
        entity.setName(dto.getName());
        entity.setDescription(dto.getDescription());
        entity.setActive(dto.getActive() != null ? dto.getActive() : true);
        return entity;
    }
}


