package com.dgtcp.gbufet_backend.budget.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrimestreDTO {
    private String publicId;
    private String libelle;
    private Integer annee;
    private String statut;
}

