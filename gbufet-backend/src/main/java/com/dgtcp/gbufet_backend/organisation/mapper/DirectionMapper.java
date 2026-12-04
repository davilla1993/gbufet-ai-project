package com.dgtcp.gbufet_backend.organisation.mapper;
import com.dgtcp.gbufet_backend.organisation.dto.DirectionDTO;
import com.dgtcp.gbufet_backend.organisation.model.Direction;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import org.springframework.stereotype.Component;

@Component
public class DirectionMapper {

    public DirectionDTO toDto(Direction entity) {
        if (entity == null) return null;
        return DirectionDTO.builder()
                .publicId(entity.getPublicId())
                .code(entity.getCode())
                .name(entity.getName())
                .active(entity.getActive())
                .build();
    }

    public Direction toEntity(DirectionDTO dto) {
        if (dto == null) return null;
        Direction entity = new Direction();
        // Le publicId n'est pas setté manuellement à la création car il est généré par BaseEntity
        entity.setCode(dto.getCode());
        entity.setName(dto.getName());
        entity.setActive(dto.getActive() != null ? dto.getActive() : true);
        return entity;
    }
}


