package com.dgtcp.gbufet_backend.prestataire.model;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "prestataires")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Prestataire extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypePrestataire typePrestataire;

    // ── Champs Entreprise ─────────────────────────────────────────────────────
    @Column(length = 200)
    private String denominationSociale;

    @Column(length = 100)
    private String formeJuridique;

    @Column(unique = true, length = 100)
    private String identifiantFiscal; // IFU / RCCM

    // ── Champs Prestataire individuel ─────────────────────────────────────────
    @Column(length = 100)
    private String nom;

    @Column(length = 100)
    private String prenom;

    @Column(length = 100)
    private String numeroPiece; // CNI ou Passeport

    @Column(length = 200)
    private String specialite;

    // ── Champs communs ────────────────────────────────────────────────────────
    @Column(nullable = false, length = 300)
    private String adresse;

    @Column(nullable = false, length = 50)
    private String telephone;

    @Column(length = 255)
    private String email;

    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;

    /** Nom d'affichage calculé selon le type */
    @Transient
    public String getDisplayName() {
        if (typePrestataire == TypePrestataire.INDIVIDUEL) {
            return (prenom != null ? prenom + " " : "") + (nom != null ? nom : "");
        }
        return denominationSociale != null ? denominationSociale : "";
    }
}


