package com.dgtcp.gbufet_backend.budget.model;

import com.dgtcp.gbufet_backend.budget.enums.ActionLigne;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Photo d'une ligne budgétaire après une action de l'élaboration (création, modification, avancement
 * dans le circuit, rejet), avec son auteur et le profil sous lequel il agissait. Valeurs recopiées :
 * l'historique reste lisible même si l'imputation ou les trimestres changent ensuite.
 * Distinct du journal d'audit (technique, réservé à l'auditeur) : il se consulte depuis l'écran de saisie.
 */
@Entity
@Table(name = "lignes_budgetaires_historique", indexes = {
        @Index(name = "idx_ligne_historique_ligne", columnList = "ligne_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LigneBudgetaireHistorique extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ligne_id", nullable = false)
    private LigneBudgetaire ligne;

    @Column(name = "date_action", nullable = false)
    private LocalDateTime dateAction;

    @Column(name = "auteur_username", nullable = false, length = 50)
    private String auteurUsername;

    /** Prénom et nom de l'auteur au moment de l'action. */
    @Column(name = "auteur_nom", nullable = false, length = 150)
    private String auteurNom;

    /** Profil actif de l'auteur (nom du rôle). */
    @Column(name = "auteur_role", length = 30)
    private String auteurRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ActionLigne action;

    @Column(name = "statut_avant", length = 5)
    private String statutAvant;

    @Column(name = "statut_apres", nullable = false, length = 5)
    private String statutApres;

    @Column(name = "nom_activite", length = 255)
    private String nomActivite;

    @Column(name = "imputation_code", length = 50)
    private String imputationCode;

    private Double quantite;
    private Long prixUnitaire;
    private Long montant;

    /** Libellés des trimestres, dans l'ordre (ex. « T1, T3 »). */
    @Column(length = 50)
    private String trimestres;

    @Column(columnDefinition = "TEXT")
    private String justification;

    /** Motif du rejet (D3B, D4B). */
    @Column(columnDefinition = "TEXT")
    private String motif;
}
