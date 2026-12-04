package com.dgtcp.gbufet_backend.iam.mapper;
import com.dgtcp.gbufet_backend.auth.protection.AccountLockout;
import com.dgtcp.gbufet_backend.iam.dto.UserDTO;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.organisation.mapper.DirectionMapper;
import com.dgtcp.gbufet_backend.organisation.mapper.PosteMapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class UserMapper {

    private final DirectionMapper directionMapper;
    private final RoleMapper roleMapper;
    private final PosteMapper posteMapper;
    private final AccountLockout accountLockout;

    public UserDTO toDto(User entity) {
        if (entity == null) return null;
        boolean locked = accountLockout.isLocked(entity);
        return UserDTO.builder()
                .publicId(entity.getPublicId())
                .username(entity.getUsername())
                .matricule(entity.getMatricule())
                .lastName(entity.getLastName())
                .firstName(entity.getFirstName())
                .email(entity.getEmail())
                .phoneNumber(entity.getPhoneNumber())
                .poste(posteMapper.toDto(entity.getPoste()))
                .active(entity.getActive())
                .locked(locked)
                .lockedUntil(locked ? entity.getLockedUntil() : null)
                .direction(directionMapper.toDto(entity.getDirection()))
                .role(roleMapper.toDto(entity.getRole()))
                .additionalRoles(entity.getAdditionalRoles().stream()
                        .map(roleMapper::toDto)
                        .collect(Collectors.toList()))
                .build();
    }
}


