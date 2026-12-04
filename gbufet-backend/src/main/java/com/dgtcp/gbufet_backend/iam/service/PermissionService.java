package com.dgtcp.gbufet_backend.iam.service;
import com.dgtcp.gbufet_backend.iam.dto.PermissionDTO;
import com.dgtcp.gbufet_backend.iam.mapper.PermissionMapper;
import com.dgtcp.gbufet_backend.iam.repository.PermissionRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class PermissionService {

    private final PermissionRepository repository;
    private final PermissionMapper mapper;

    @Transactional(readOnly = true)
    public List<PermissionDTO> getAll() {
        return repository.findAll().stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }
}


