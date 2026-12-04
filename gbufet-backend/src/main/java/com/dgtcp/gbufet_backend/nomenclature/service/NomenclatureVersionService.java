package com.dgtcp.gbufet_backend.nomenclature.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.nomenclature.dto.NomenclatureVersionDTO;
import com.dgtcp.gbufet_backend.nomenclature.enums.NomenclatureVersionStatut;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.nomenclature.model.NomenclatureVersion;
import com.dgtcp.gbufet_backend.nomenclature.repository.NomenclatureRepository;
import com.dgtcp.gbufet_backend.nomenclature.repository.NomenclatureVersionRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class NomenclatureVersionService {

    private final NomenclatureVersionRepository versionRepository;
    private final NomenclatureRepository nomenclatureRepository;
    private final AuditService auditService;
    private final RowLocker rowLocker;

    @Transactional(readOnly = true)
    public List<NomenclatureVersionDTO> getAll() {
        return versionRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public NomenclatureVersionDTO getActive() {
        return versionRepository.findByStatut(NomenclatureVersionStatut.ACTIVE)
                .map(this::toDto)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.NO_ACTIVE_VERSION));
    }

    public NomenclatureVersionDTO create(NomenclatureVersionDTO dto) {
        if (versionRepository.existsByCode(dto.getCode())) {
            throw new BusinessException(String.format(ErrorMessages.VERSION_CODE_ALREADY_EXISTS, dto.getCode()));
        }
        NomenclatureVersion version = NomenclatureVersion.builder()
                .code(dto.getCode())
                .libelle(dto.getLibelle())
                .statut(NomenclatureVersionStatut.BROUILLON)
                .build();
        NomenclatureVersion saved = versionRepository.save(version);
        auditService.logAction("CREATE", "NOMENCLATURE_VERSION", saved.getPublicId(),
                "Création version nomenclature: " + saved.getCode(), AuditLog.ActionStatus.SUCCESS);
        return toDto(saved);
    }

    /**
     * Duplique tous les éléments de nomenclature d'une version source vers une nouvelle version BROUILLON.
     */
    public NomenclatureVersionDTO duplicate(String sourcePublicId, NomenclatureVersionDTO dto) {
        NomenclatureVersion source = versionRepository.findByPublicId(sourcePublicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.VERSION_SOURCE_NOT_FOUND));

        NomenclatureVersionDTO newVersionDto = create(dto);
        NomenclatureVersion newVersion = versionRepository.findByPublicId(newVersionDto.getPublicId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.INTERNAL_SERVER_ERROR));

        List<Nomenclature> sourceItems = nomenclatureRepository.findAllByVersion(source);

        // Copier dans l'ordre des niveaux pour garantir que les parents existent avant les enfants
        // Utiliser une map pour retrouver les nouveaux parents par leur code (unique dans une version)
        java.util.Map<String, Nomenclature> newItemsByCode = new java.util.HashMap<>();

        sourceItems.stream()
                .sorted((a, b) -> a.getNiveau().compareTo(b.getNiveau()))
                .forEach(item -> {
                    Nomenclature copy = new Nomenclature();
                    copy.setCode(item.getCode());
                    copy.setLibelle(item.getLibelle());
                    copy.setNiveau(item.getNiveau());
                    copy.setVersion(newVersion);
                    
                    if (item.getParent() != null) {
                        copy.setParent(newItemsByCode.get(item.getParent().getCode()));
                    }
                    
                    Nomenclature savedCopy = nomenclatureRepository.save(copy);
                    newItemsByCode.put(savedCopy.getCode(), savedCopy);
                });

        auditService.logAction("DUPLICATE", "NOMENCLATURE_VERSION", newVersion.getPublicId(),
                "Duplication depuis version: " + source.getCode(), AuditLog.ActionStatus.SUCCESS);
        return toDto(newVersion);
    }

    /**
     * Active une version : archive la version ACTIVE courante, passe celle-ci en ACTIVE.
     */
    public NomenclatureVersionDTO activate(String publicId) {
        NomenclatureVersion toActivate = versionRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.VERSION_NOT_FOUND));

        // Verrou sur la version active avant l'archivage : deux activations simultanées s'enchaînent
        // au lieu de produire deux versions ACTIVE. Le verrou est pris en premier (même ordre pour tous).
        versionRepository.findByStatut(NomenclatureVersionStatut.ACTIVE).ifPresent(rowLocker::lock);
        // Statut relu après verrou : une activation concurrente a pu changer l'état
        rowLocker.lock(toActivate);

        if (toActivate.getStatut() == NomenclatureVersionStatut.ARCHIVEE) {
            throw new BusinessException(ErrorMessages.VERSION_ARCHIVED_NOT_ACTIVATABLE);
        }
        if (toActivate.getStatut() == NomenclatureVersionStatut.ACTIVE) {
            throw new BusinessException(ErrorMessages.VERSION_ALREADY_ACTIVE);
        }
        if (nomenclatureRepository.countByVersion(toActivate) == 0) {
            throw new BusinessException(ErrorMessages.VERSION_EMPTY_NOT_ACTIVATABLE);
        }

        // Archiver la version actuellement active (relue après verrou)
        versionRepository.findByStatut(NomenclatureVersionStatut.ACTIVE)
                .ifPresent(current -> {
                    current.setStatut(NomenclatureVersionStatut.ARCHIVEE);
                    versionRepository.save(current);
                });

        toActivate.setStatut(NomenclatureVersionStatut.ACTIVE);
        NomenclatureVersion saved = versionRepository.save(toActivate);

        auditService.logAction("ACTIVATE", "NOMENCLATURE_VERSION", saved.getPublicId(),
                "Activation version nomenclature: " + saved.getCode(), AuditLog.ActionStatus.SUCCESS);
        return toDto(saved);
    }

    private NomenclatureVersionDTO toDto(NomenclatureVersion v) {
        return NomenclatureVersionDTO.builder()
                .publicId(v.getPublicId())
                .code(v.getCode())
                .libelle(v.getLibelle())
                .statut(v.getStatut())
                .nombreElements(nomenclatureRepository.countByVersion(v))
                .build();
    }
}


