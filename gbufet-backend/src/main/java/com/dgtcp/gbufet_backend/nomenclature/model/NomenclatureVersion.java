package com.dgtcp.gbufet_backend.nomenclature.model;
import com.dgtcp.gbufet_backend.nomenclature.enums.NomenclatureVersionStatut;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "nomenclature_versions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NomenclatureVersion extends BaseEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 255)
    private String libelle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private NomenclatureVersionStatut statut = NomenclatureVersionStatut.BROUILLON;
}


