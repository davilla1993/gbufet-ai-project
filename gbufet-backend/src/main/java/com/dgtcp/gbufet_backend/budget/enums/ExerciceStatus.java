package com.dgtcp.gbufet_backend.budget.enums;

import lombok.Getter;

@Getter
public enum ExerciceStatus {
    OUVERT("Ouvert"),
    CLOS("Clos");

    private final String label;

    ExerciceStatus(String label) {
        this.label = label;
    }
}

