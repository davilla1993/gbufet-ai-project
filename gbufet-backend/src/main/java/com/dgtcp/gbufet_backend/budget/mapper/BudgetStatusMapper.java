package com.dgtcp.gbufet_backend.budget.mapper;
import com.dgtcp.gbufet_backend.budget.dto.BudgetStatusDTO;
import com.dgtcp.gbufet_backend.budget.model.BudgetStatus;

import org.springframework.stereotype.Component;

@Component
public class BudgetStatusMapper {

    public BudgetStatusDTO toDto(BudgetStatus entity) {
        if (entity == null) return null;
        return BudgetStatusDTO.builder()
                .publicId(entity.getPublicId())
                .code(entity.getCode())
                .libelle(entity.getLibelle())
                .build();
    }
}


