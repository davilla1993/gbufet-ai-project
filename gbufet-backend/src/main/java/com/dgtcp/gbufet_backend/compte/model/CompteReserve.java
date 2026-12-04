package com.dgtcp.gbufet_backend.compte.model;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "comptes_reserve")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class CompteReserve extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercice_id", nullable = false, unique = true)
    private ExerciceBudgetaire exercice;

    /** Solde courant en FCFA (mis à jour à chaque opération) */
    @Builder.Default
    @Column(nullable = false)
    private Long solde = 0L;
}


