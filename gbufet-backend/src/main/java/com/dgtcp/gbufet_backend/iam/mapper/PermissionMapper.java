package com.dgtcp.gbufet_backend.iam.mapper;
import com.dgtcp.gbufet_backend.iam.dto.PermissionDTO;
import com.dgtcp.gbufet_backend.iam.model.Permission;
import com.dgtcp.gbufet_backend.iam.service.AdminSafeguards;

import org.springframework.stereotype.Component;

@Component
public class PermissionMapper {

    public PermissionDTO toDto(Permission entity) {
        if (entity == null) return null;
        return PermissionDTO.builder()
                .publicId(entity.getPublicId())
                .name(entity.getName())
                .description(entity.getDescription())
                .reservee(AdminSafeguards.reservation(entity.getName()))
                .build();
    }

    public Permission toEntity(PermissionDTO dto) {
        if (dto == null) return null;
        Permission entity = new Permission();
        entity.setName(dto.getName());
        entity.setDescription(dto.getDescription());
        return entity;
    }
}


