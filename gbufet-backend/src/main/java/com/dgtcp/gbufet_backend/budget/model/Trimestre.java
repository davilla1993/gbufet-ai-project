package com.dgtcp.gbufet_backend.budget.model;
import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "trimestres")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Trimestre extends BaseEntity {

    @Column(nullable = false, length = 50)
    private String libelle;

    @Column(nullable = false)
    private Integer annee;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private TrimestreStatut statut = TrimestreStatut.INACTIF;

    /** Numéro du trimestre (1 à 4) d'après son libellé « T1 »… ; null si le libellé n'en contient pas. */
    public Integer numero() {
        String chiffres = libelle == null ? "" : libelle.replaceAll("[^0-9]", "");
        return chiffres.isEmpty() ? null : Integer.parseInt(chiffres);
    }
}


