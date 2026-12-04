package com.dgtcp.gbufet_backend.cloture.model;

import com.dgtcp.gbufet_backend.cloture.enums.CibleCloture;
import com.dgtcp.gbufet_backend.cloture.enums.NatureVisa;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Visa préalable à une clôture : attestation, par son titulaire, que plus rien n'est en cours dans son
 * périmètre. Sans les visas requis, l'OD ne peut pas clôturer. Un seul visa par cible et par nature ;
 * retirer un visa supprime la ligne (la trace reste au journal d'audit).
 */
@Entity
@Table(name = "visas_cloture", uniqueConstraints = @UniqueConstraint(
        name = "uk_visa_cloture_cible_nature", columnNames = {"cible_type", "cible_public_id", "nature"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VisaCloture extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "cible_type", nullable = false, length = 20)
    private CibleCloture cibleType;

    /** publicId du trimestre ou de l'exercice visé. */
    @Column(name = "cible_public_id", nullable = false, length = 36)
    private String ciblePublicId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NatureVisa nature;

    @Column(name = "auteur_username", nullable = false, length = 50)
    private String auteurUsername;

    /** Prénom et nom de l'auteur au moment du visa, pour l'affichage. */
    @Column(name = "auteur_nom", nullable = false, length = 150)
    private String auteurNom;
}
