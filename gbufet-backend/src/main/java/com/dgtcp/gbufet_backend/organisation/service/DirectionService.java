package com.dgtcp.gbufet_backend.organisation.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.organisation.dto.DirectionDTO;
import com.dgtcp.gbufet_backend.organisation.mapper.DirectionMapper;
import com.dgtcp.gbufet_backend.organisation.model.Direction;
import com.dgtcp.gbufet_backend.organisation.repository.DirectionRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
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
public class DirectionService {

    private final DirectionRepository directionRepository;
    private final LigneBudgetaireRepository ligneBudgetaireRepository;
    private final UserRepository userRepository;
    private final DirectionMapper directionMapper;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<DirectionDTO> getAllDirections() {
        return directionRepository.findAll().stream()
                .map(directionMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DirectionDTO getDirectionByPublicId(String publicId) {
        return directionRepository.findByPublicId(publicId)
                .map(directionMapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
    }

    public DirectionDTO createDirection(DirectionDTO dto) {
        Direction direction = directionMapper.toEntity(dto);
        Direction saved = directionRepository.save(direction);
        auditService.logAction("CREATE", "DIRECTION", saved.getPublicId(), "Création de la direction: " + saved.getName(), AuditLog.ActionStatus.SUCCESS);
        return directionMapper.toDto(saved);
    }
    public DirectionDTO updateDirection(String publicId, DirectionDTO dto) {
        Direction direction = directionRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

        boolean codeChanged = !direction.getCode().equalsIgnoreCase(dto.getCode());
        if (codeChanged) {
            boolean enUsage = ligneBudgetaireRepository.existsByDirection(direction)
                           || userRepository.existsByDirection(direction);
            if (enUsage) {
                throw new BusinessException(
                    String.format(ErrorMessages.DIRECTION_CODE_CHANGE_FORBIDDEN, direction.getName()));
            }
        }

        String ancienCode = direction.getCode();
        String ancienNom = direction.getName();

        direction.setCode(dto.getCode());
        direction.setName(dto.getName());
        direction.setActive(dto.getActive());

        Direction saved = directionRepository.save(direction);
        auditService.logAction("UPDATE", "DIRECTION", saved.getPublicId(),
                "Mise à jour de la direction: nom \"" + ancienNom + "\" -> \"" + saved.getName()
                        + "\", code \"" + ancienCode + "\" -> \"" + saved.getCode() + "\"",
                AuditLog.ActionStatus.SUCCESS);
        return directionMapper.toDto(saved);
    }

    public void deleteDirection(String publicId) {
        Direction direction = directionRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

        if (ligneBudgetaireRepository.existsByDirection(direction)) {
            throw new BusinessException(
                String.format(ErrorMessages.DIRECTION_DELETE_USED_IN_LIGNES, direction.getName()));
        }
        if (userRepository.existsByDirection(direction)) {
            throw new BusinessException(
                String.format(ErrorMessages.DIRECTION_DELETE_USED_IN_USERS, direction.getName()));
        }

        auditService.logAction("DELETE", "DIRECTION", direction.getPublicId(),
                "Suppression de la direction: " + direction.getName(), AuditLog.ActionStatus.SUCCESS);
        directionRepository.delete(direction);
    }
}


