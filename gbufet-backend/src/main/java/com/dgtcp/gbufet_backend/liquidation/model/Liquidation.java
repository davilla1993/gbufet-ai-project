package com.dgtcp.gbufet_backend.liquidation.model;

import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.prestataire.model.Prestataire;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
// Clés étrangères et statuts filtrés par les écrans (PostgreSQL n'indexe pas les clés étrangères).
@Table(name = "liquidations", indexes = {
        @Index(name = "idx_liquidation_ligne",  columnList = "ligne_budgetaire_id"),
        @Index(name = "idx_liquidation_statut", columnList = "liquidation_statut_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Liquidation extends BaseEntity {
    @Column(unique = true, length = 50)
    private String reference;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ligne_budgetaire_id", nullable = false)
    private LigneBudgetaire ligneBudgetaire;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_liquidation", nullable = false, length = 30)
    private TypeLiquidation typeLiquidation;

    /**
     * Prestataire — obligatoire si type = PRESTATION_EXTERNE, null si
     * DEPENSE_INTERNE
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prestataire_id", nullable = true)
    private Prestataire prestataire;

    /**
     * Bénéficiaire — obligatoire si type = DEPENSE_INTERNE (ex: "Salaires agents
     * d'appui")
     */
    @Column(length = 300)
    private String beneficiaire;

    /**
     * Objet de la liquidation — obligatoire si type = PRESTATION_EXTERNE (ex : « Acquisition de
     * 2 véhicules administratifs »). Repris dans le libellé du débit du compte de réserve.
     */
    @Column(length = 150)
    private String objet;

    @Column(nullable = false)
    private Long montant;

    private String numeroBonCommande;
    private String numeroBonLivraison;
    private String numeroFacture;
    private String autrePiece;

    @Column(nullable = false)
    private Integer trimestre; // 1, 2, 3 ou 4

    @Column(nullable = false)
    private LocalDate dateLiquidation;

    @Column(columnDefinition = "TEXT")
    private String observation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "liquidation_statut_id", nullable = false)
    private LiquidationStatut statut;

    @Column(columnDefinition = "TEXT")
    private String motifRejet;

}
