package com.dgtcp.gbufet_backend.budget.enums;

import lombok.Getter;

@Getter
public enum TrimestreStatut {
    INACTIF("Inactif"),
    OUVERT("Ouvert"),
    CLOTURE("Clôturé");

    private final String label;

    TrimestreStatut(String label) {
        this.label = label;
    }
}