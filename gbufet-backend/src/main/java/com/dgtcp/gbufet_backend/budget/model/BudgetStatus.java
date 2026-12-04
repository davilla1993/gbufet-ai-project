package com.dgtcp.gbufet_backend.budget.model;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "t_budget_status")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BudgetStatus extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String libelle;
}


