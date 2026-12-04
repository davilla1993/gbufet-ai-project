package com.dgtcp.gbufet_backend.liquidation.model;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "t_liquidation_statuts")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class LiquidationStatut extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String libelle;
}


