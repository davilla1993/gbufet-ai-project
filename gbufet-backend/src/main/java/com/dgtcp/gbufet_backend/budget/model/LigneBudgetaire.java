package com.dgtcp.gbufet_backend.budget.model;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.organisation.model.Direction;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
// Clés étrangères et statuts filtrés par les écrans (PostgreSQL n'indexe pas les clés étrangères).
@Table(name = "lignes_budgetaires", indexes = {
        @Index(name = "idx_ligne_direction",    columnList = "direction_id"),
        @Index(name = "idx_ligne_exercice",     columnList = "exercice_id"),
        @Index(name = "idx_ligne_statut",       columnList = "budget_status_id"),
        @Index(name = "idx_ligne_nomenclature", columnList = "nomenclature_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LigneBudgetaire extends BaseEntity {

    @Column(length = 255)
    private String nomActivite;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nomenclature_id", nullable = true) // Can be set later
    private Nomenclature nomenclature;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "direction_id", nullable = false)
    private Direction direction;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercice_id", nullable = false)
    private ExerciceBudgetaire exercice;

    @Builder.Default
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "ligne_trimestres",
        joinColumns = @JoinColumn(name = "ligne_id"),
        inverseJoinColumns = @JoinColumn(name = "trimestre_id")
    )
    private Set<Trimestre> trimestres = new HashSet<>();

    private Double quantite;
    private Long prixUnitaire;
    
    // Optional amount during initial entry
    private Long montantPrevisionnel;

    /**
     * Prévisionnel au moment de l'adoption (D4A), jamais modifié ensuite : les aménagements
     * (virements, réaffectations, reports de reliquat) ne changent que {@link #montantPrevisionnel}.
     * {@code null} tant que la ligne n'est pas adoptée.
     */
    private Long montantInitial;

    @Column(columnDefinition = "TEXT")
    private String justification;

    @Column(columnDefinition = "TEXT")
    private String motifRejet;
    
    @Builder.Default
    @Column(nullable = false)
    private Boolean isHorsBudget = false;

    /** Fige le montant initial à l'adoption ; sans effet si la ligne a déjà été adoptée. */
    public void figerMontantInitial() {
        if (montantInitial == null) {
            montantInitial = montantPrevisionnel != null ? montantPrevisionnel : 0L;
        }
    }

    // Computed execution per line if needed later, but typically handled by Liquidation records
    @Builder.Default
    private Long montantExecute = 0L;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "budget_status_id", nullable = false)
    private BudgetStatus statut;

    /**
     * Ligne rejetée (D3B, D4B) dont celle-ci est la correction ; null pour une ligne saisie normalement.
     * Unique : une ligne rejetée ne se corrige qu'une fois.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ligne_origine_id", unique = true)
    private LigneBudgetaire ligneOrigine;
}


