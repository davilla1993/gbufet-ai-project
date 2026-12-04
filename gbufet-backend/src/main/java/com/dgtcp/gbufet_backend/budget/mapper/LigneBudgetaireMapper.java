package com.dgtcp.gbufet_backend.budget.mapper;
import com.dgtcp.gbufet_backend.budget.dto.LigneBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.nomenclature.mapper.NomenclatureMapper;
import com.dgtcp.gbufet_backend.organisation.mapper.DirectionMapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class LigneBudgetaireMapper {

    private final NomenclatureMapper nomenclatureMapper;
    private final DirectionMapper directionMapper;
    private final BudgetStatusMapper statusMapper;
    private final TrimestreMapper trimestreMapper;

    public LigneBudgetaireDTO toDto(LigneBudgetaire entity) {
        if (entity == null) return null;

        long totalExec = entity.getMontantExecute() != null ? entity.getMontantExecute() : 0L;

        return LigneBudgetaireDTO.builder()
                .publicId(entity.getPublicId())
                .nomenclature(nomenclatureMapper.toDto(entity.getNomenclature()))
                .direction(directionMapper.toDto(entity.getDirection()))
                .exercicePublicId(entity.getExercice().getPublicId())
                .quantite(entity.getQuantite())
                .prixUnitaire(entity.getPrixUnitaire())
                .montantPrevisionnel(entity.getMontantPrevisionnel())
                .montantExecute(entity.getMontantExecute() != null ? entity.getMontantExecute() : 0L)
                .montantInitial(entity.getMontantInitial())
                .justification(entity.getJustification())
                .motifRejet(entity.getMotifRejet())
                .nomActivite(entity.getNomActivite())
                .isHorsBudget(entity.getIsHorsBudget())
                .trimestrePublicIds(entity.getTrimestres().stream()
                        .map(t -> t.getPublicId())
                        .collect(Collectors.toList()))
                .trimestres(entity.getTrimestres().stream()
                        .sorted(Comparator.comparing(Trimestre::getLibelle))
                        .map(trimestreMapper::toDto)
                        .collect(Collectors.toList()))
                .totalExecutions(totalExec)
                .disponible(entity.getMontantPrevisionnel() - totalExec)
                .statut(statusMapper.toDto(entity.getStatut()))
                .build();
    }

    public LigneBudgetaire toEntity(LigneBudgetaireDTO dto) {
        if (dto == null) return null;
        LigneBudgetaire entity = new LigneBudgetaire();
        entity.setQuantite(dto.getQuantite());
        entity.setPrixUnitaire(dto.getPrixUnitaire());
        entity.setMontantPrevisionnel(dto.getMontantPrevisionnel());
        entity.setJustification(dto.getJustification());
        entity.setNomActivite(dto.getNomActivite());
        entity.setIsHorsBudget(dto.getIsHorsBudget() != null ? dto.getIsHorsBudget() : false);
        return entity;
    }
}


