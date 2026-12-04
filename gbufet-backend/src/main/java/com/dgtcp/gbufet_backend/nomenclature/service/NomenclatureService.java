package com.dgtcp.gbufet_backend.nomenclature.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.nomenclature.dto.NomenclatureDTO;
import com.dgtcp.gbufet_backend.nomenclature.enums.NomenclatureVersionStatut;
import com.dgtcp.gbufet_backend.nomenclature.mapper.NomenclatureMapper;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.nomenclature.model.NomenclatureVersion;
import com.dgtcp.gbufet_backend.nomenclature.repository.NomenclatureRepository;
import com.dgtcp.gbufet_backend.nomenclature.repository.NomenclatureVersionRepository;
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
public class NomenclatureService {

    private final NomenclatureRepository repository;
    private final NomenclatureVersionRepository versionRepository;
    private final LigneBudgetaireRepository ligneRepository;
    private final NomenclatureMapper mapper;
    private final AuditService auditService;

    // ─── Lecture ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<NomenclatureDTO> getByVersion(String versionPublicId) {
        NomenclatureVersion version = findVersion(versionPublicId);
        return repository.findAllByVersionOrderByCodeAsc(version).stream().map(mapper::toDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<NomenclatureDTO> getByVersionAndNiveau(String versionPublicId, Integer niveau) {
        NomenclatureVersion version = findVersion(versionPublicId);
        return repository.findAllByVersionAndNiveauOrderByCodeAsc(version, niveau)
                .stream().map(mapper::toDto).collect(Collectors.toList());
    }

    /** Retourne les chapitres (niveau 1) de la version ACTIVE — point d'entrée principal du formulaire Saisie. */
    @Transactional(readOnly = true)
    public List<NomenclatureDTO> getByActiveVersionAndNiveau(Integer niveau) {
        NomenclatureVersion active = versionRepository.findByStatut(NomenclatureVersionStatut.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.NO_ACTIVE_VERSION));
        return repository.findAllByVersionAndNiveauOrderByCodeAsc(active, niveau)
                .stream().map(mapper::toDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public NomenclatureDTO getOne(String publicId) {
        return repository.findByPublicId(publicId).map(mapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public List<NomenclatureDTO> getChildren(String parentPublicId) {
        Nomenclature parent = repository.findByPublicId(parentPublicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        return repository.findAllByParentOrderByCodeAsc(parent).stream().map(mapper::toDto).collect(Collectors.toList());
    }

    // ─── Écriture ─────────────────────────────────────────────────────────────

    /** Ajout autorisé sur BROUILLON et ACTIVE. Interdit sur ARCHIVEE. */
    @Transactional
    public NomenclatureDTO create(NomenclatureDTO dto) {
        NomenclatureVersion version = findVersion(dto.getVersionPublicId());

        if (version.getStatut() == NomenclatureVersionStatut.ARCHIVEE) {
            throw new BusinessException(ErrorMessages.VERSION_ARCHIVED_NOT_EDITABLE);
        }

        Nomenclature parent = resolveParent(dto, version, null);
        assertNiveauCoherent(dto.getNiveau(), parent);

        Nomenclature entity = mapper.toEntity(dto);
        entity.setVersion(version);
        entity.setParent(parent);

        Nomenclature saved = repository.save(entity);
        auditService.logAction("CREATE", "NOMENCLATURE", saved.getPublicId(),
                "Création: " + saved.getCode(), AuditLog.ActionStatus.SUCCESS);
        return mapper.toDto(saved);
    }

    /** Modification interdite sur ACTIVE et ARCHIVEE, et sur tout élément déjà utilisé dans une ligne budgétaire. */
    @Transactional
    public NomenclatureDTO updateNomenclature(String publicId, NomenclatureDTO dto) {
        Nomenclature entity = repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

        assertVersionIsBrouillon(entity.getVersion(), "modifier");

        if (ligneRepository.existsByNomenclature(entity)) {
            throw new BusinessException(
                String.format(ErrorMessages.NOMENCLATURE_IN_USE, entity.getCode())
            );
        }

        Nomenclature parent = resolveParent(dto, entity.getVersion(), entity);
        assertNiveauCoherent(dto.getNiveau(), parent);
        // Changer de niveau avec des enfants rendrait leur niveau incohérent
        if (!dto.getNiveau().equals(entity.getNiveau()) && repository.existsByParent(entity)) {
            throw new BusinessException(String.format(ErrorMessages.NOMENCLATURE_HAS_CHILDREN, entity.getCode()));
        }

        String avant = decrire(entity);
        entity.setCode(dto.getCode());
        entity.setLibelle(dto.getLibelle());
        entity.setNiveau(dto.getNiveau());
        entity.setParent(parent);

        Nomenclature saved = repository.save(entity);
        auditService.logAction("UPDATE", "NOMENCLATURE", saved.getPublicId(),
                "Mise à jour: " + saved.getCode() + " — avant : " + avant + " ; après : " + decrire(saved),
                AuditLog.ActionStatus.SUCCESS);
        return mapper.toDto(saved);
    }

    /** Suppression interdite sur ACTIVE et ARCHIVEE — uniquement BROUILLON. */
    @Transactional
    public void delete(String publicId) {
        Nomenclature entity = repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

        assertVersionIsBrouillon(entity.getVersion(), "supprimer");

        if (repository.existsByParent(entity)) {
            throw new BusinessException(String.format(ErrorMessages.NOMENCLATURE_HAS_CHILDREN, entity.getCode()));
        }

        repository.delete(entity);
        auditService.logAction("DELETE", "NOMENCLATURE", publicId,
                "Suppression: " + entity.getCode(), AuditLog.ActionStatus.SUCCESS);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private NomenclatureVersion findVersion(String publicId) {
        if (publicId == null) throw new BusinessException(ErrorMessages.VERSION_PUBLIC_ID_REQUIRED);
        return versionRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.VERSION_NOT_FOUND));
    }

    /**
     * Parent demandé : de la même version, différent de l'élément modifié et hors de ses descendants
     * (un élément ne peut pas être rattaché à l'un de ses propres enfants). Null si aucun parent.
     */
    private Nomenclature resolveParent(NomenclatureDTO dto, NomenclatureVersion version, Nomenclature element) {
        if (dto.getParentPublicId() == null || dto.getParentPublicId().isBlank()) return null;
        Nomenclature parent = repository.findByPublicId(dto.getParentPublicId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        if (!parent.getVersion().getId().equals(version.getId())) {
            throw new BusinessException(ErrorMessages.NOMENCLATURE_PARENT_OTHER_VERSION);
        }
        // Remonte la chaîne des ascendants du parent : si elle croise l'élément, le rattachement ferait un cycle
        for (Nomenclature ascendant = parent; element != null && ascendant != null; ascendant = ascendant.getParent()) {
            if (ascendant.getId().equals(element.getId())) {
                throw new BusinessException(ErrorMessages.NOMENCLATURE_PARENT_CYCLE);
            }
        }
        return parent;
    }

    /** Niveau = niveau du parent + 1, ou 1 sans parent ; trois niveaux au plus. */
    private void assertNiveauCoherent(Integer niveau, Nomenclature parent) {
        int attendu = parent == null ? 1 : parent.getNiveau() + 1;
        if (attendu > 3) {
            throw new BusinessException(ErrorMessages.NOMENCLATURE_NIVEAU_MAX);
        }
        if (niveau == null || niveau != attendu) {
            throw new BusinessException(String.format(ErrorMessages.NOMENCLATURE_NIVEAU_MISMATCH, niveau, attendu));
        }
    }

    private String decrire(Nomenclature n) {
        return "code=" + n.getCode() + ", libellé=" + n.getLibelle() + ", niveau=" + n.getNiveau()
                + ", parent=" + (n.getParent() == null ? "aucun" : n.getParent().getCode());
    }

    private void assertVersionIsBrouillon(NomenclatureVersion version, String action) {
        if (version.getStatut() != NomenclatureVersionStatut.BROUILLON) {
            throw new BusinessException(
                String.format(ErrorMessages.VERSION_NOT_BROUILLON, action, version.getStatut().name().toLowerCase())
            );
        }
    }
}


