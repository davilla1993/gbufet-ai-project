package com.dgtcp.gbufet_backend.nomenclature.model;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "nomenclatures", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"code", "version_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Nomenclature extends BaseEntity {

    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 255)
    private String libelle;

    @Column(nullable = false)
    private Integer niveau;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Nomenclature parent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "version_id", nullable = false)
    private NomenclatureVersion version;

    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;
}


