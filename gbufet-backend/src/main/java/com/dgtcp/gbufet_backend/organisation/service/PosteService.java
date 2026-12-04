package com.dgtcp.gbufet_backend.organisation.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.organisation.dto.PosteDTO;
import com.dgtcp.gbufet_backend.organisation.mapper.PosteMapper;
import com.dgtcp.gbufet_backend.organisation.model.Poste;
import com.dgtcp.gbufet_backend.organisation.repository.PosteRepository;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class PosteService {

    private final PosteRepository posteRepository;
    private final PosteMapper posteMapper;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<PosteDTO> getAllPostes() {
        return posteRepository.findAll().stream()
                .map(posteMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PosteDTO getPosteByPublicId(String publicId) {
        return posteRepository.findByPublicId(publicId)
                .map(posteMapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
    }

    public PosteDTO createPoste(PosteDTO dto) {
        Poste poste = posteMapper.toEntity(dto);
        Poste saved = posteRepository.save(poste);
        auditService.logAction("CREATE", "POSTE", saved.getPublicId(), "Création du poste: " + saved.getName(), AuditLog.ActionStatus.SUCCESS);
        return posteMapper.toDto(saved);
    }
    public PosteDTO updatePoste(String publicId, PosteDTO dto) {
        Poste poste = posteRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

        poste.setCode(dto.getCode());
        poste.setName(dto.getName());
        poste.setDescription(dto.getDescription());
        poste.setActive(dto.getActive());

        Poste saved = posteRepository.save(poste);
        auditService.logAction("UPDATE", "POSTE", saved.getPublicId(), "Mise à jour du poste: " + saved.getName(), AuditLog.ActionStatus.SUCCESS);
        return posteMapper.toDto(saved);
    }
}


