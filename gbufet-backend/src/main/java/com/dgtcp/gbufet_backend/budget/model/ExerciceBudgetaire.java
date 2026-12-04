package com.dgtcp.gbufet_backend.budget.model;
import com.dgtcp.gbufet_backend.budget.enums.ExerciceStatus;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "exercices_budgetaires")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExerciceBudgetaire extends BaseEntity {

    @Column(nullable = false, unique = true)
    private Integer annee;

    @Column(nullable = false, length = 100)
    private String libelle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExerciceStatus statut;

    @Column(nullable = false)
    private LocalDate dateOuverture;

    private LocalDate dateCloture;

    @Builder.Default
    @Column(columnDefinition = "boolean not null default true")
    private boolean saisieOuverte = true;

    /** Dernier numéro de référence de liquidation attribué (jamais décrémenté). Vide : pas encore initialisé. */
    private Long dernierNumeroLiquidation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reference_id")
    private ExerciceBudgetaire exerciceReference;
}


