package com.dgtcp.gbufet_backend.iam.mapper;
import com.dgtcp.gbufet_backend.iam.dto.RoleDTO;
import com.dgtcp.gbufet_backend.iam.model.Role;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class RoleMapper {

    private final PermissionMapper permissionMapper;

    public RoleDTO toDto(Role entity) {
        if (entity == null) return null;
        return RoleDTO.builder()
                .publicId(entity.getPublicId())
                .name(entity.getName())
                .description(entity.getDescription())
                .active(entity.getActive())
                .permissions(entity.getPermissions() != null ?
                        entity.getPermissions().stream()
                        .map(permissionMapper::toDto)
                        .collect(Collectors.toSet()) : null)
                .build();
    }

    public Role toEntity(RoleDTO dto) {
        if (dto == null) return null;
        Role entity = new Role();
        entity.setName(dto.getName());
        entity.setDescription(dto.getDescription());
        return entity;
    }
}


