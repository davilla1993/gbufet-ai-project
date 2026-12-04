package com.dgtcp.gbufet_backend.compte.model;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
// Clés étrangères et statuts filtrés par les écrans (PostgreSQL n'indexe pas les clés étrangères).
@Table(name = "operations_compte", indexes = {
        @Index(name = "idx_operation_compte", columnList = "compte_reserve_id"),
        @Index(name = "idx_operation_statut", columnList = "statut_code")
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class OperationCompte extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compte_reserve_id", nullable = false)
    private CompteReserve compteReserve;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TypeOperation typeOperation;

    @Column(nullable = false)
    private Long montant;

    @Column(nullable = false, length = 300)
    private String libelle;

    @Column(length = 100)
    private String reference;

    @Column(nullable = false)
    private LocalDate dateOperation;

    /** Solde du compte avant cette opération */
    @Column(nullable = false)
    private Long soldeAvant;

    /** Solde du compte après cette opération */
    @Column(nullable = false)
    private Long soldeApres;

    @Column(name = "statut_code", nullable = true, length = 10)
    @Builder.Default
    private String statutCode = "FR1";

    @Column(name = "motif_rejet", length = 500)
    private String motifRejet;

    /** Opération générée par le système : report du solde de l'exercice précédent (jamais saisie par un utilisateur). */
    @Column(nullable = false, columnDefinition = "boolean default false")
    @Builder.Default
    private boolean reportSolde = false;

    /** Débit de liquidation passé en dépassement du solde, sur autorisation du TGE (statut C4T). */
    @Column(nullable = false, columnDefinition = "boolean default false")
    @Builder.Default
    private boolean depassementAutorise = false;

    /** Moment où l'opération est portée au solde (FR3A) : ordre du relevé, celui de l'enchaînement des soldes. */
    private Instant dateComptabilisation;
}


