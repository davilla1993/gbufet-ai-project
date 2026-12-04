package com.dgtcp.gbufet_backend.budget.model;

import com.dgtcp.gbufet_backend.budget.enums.StatutAmenagement;
import com.dgtcp.gbufet_backend.budget.enums.TypeAmenagement;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
// Clés étrangères et statuts filtrés par les écrans (PostgreSQL n'indexe pas les clés étrangères).
@Table(name = "amenagements_budgetaires", indexes = {
        @Index(name = "idx_amenagement_exercice", columnList = "exercice_id"),
        @Index(name = "idx_amenagement_statut",   columnList = "statut"),
        @Index(name = "idx_amenagement_source",   columnList = "source_ligne_id"),
        @Index(name = "idx_amenagement_cible",    columnList = "cible_ligne_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AmenagementBudgetaire extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TypeAmenagement type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutAmenagement statut;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_ligne_id", nullable = false)
    private LigneBudgetaire sourceLigne;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cible_ligne_id", nullable = false)
    private LigneBudgetaire cibleLigne;

    @Column(nullable = false)
    private Long montant;

    private Double nouvelleQuantiteSource;
    private Double nouvelleQuantiteCible;

    @Column(columnDefinition = "TEXT")
    private String motifRejet;

    @Column(length = 150)
    private String soumisParNom;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercice_id", nullable = false)
    private ExerciceBudgetaire exercice;
}