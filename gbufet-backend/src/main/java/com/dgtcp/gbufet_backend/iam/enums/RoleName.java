package com.dgtcp.gbufet_backend.iam.enums;
import com.dgtcp.gbufet_backend.organisation.model.Direction;

import lombok.Getter;

@Getter
public enum RoleName {

    ADMIN("Administrateur"),
    OP("Ordonnateur Principal"),
    OD("Ordonnateur Délégué"),
    TGE("Trésorier Général de l'État"),
    FONDE("Fondé de pouvoir"),
    CDFM("Chef Division Finances et Matériel"),
    CDCF("Chef Division Consignation des Fonds"),
    AFM("Agent Finances et Matériel"),
    REF("Référent budgétaire"),
    DIRECTEUR("Directeur de direction"),
    ACF("Agent Consignation des Fonds"),
    AUDITOR("Auditeur");

    private final String displayName;

    RoleName(String displayName) {
        this.displayName = displayName;
    }
}


