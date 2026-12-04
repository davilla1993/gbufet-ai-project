package com.dgtcp.gbufet_backend.budget.dto;

import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import jakarta.validation.constraints.NotBlank;

/** Corps de {@code PATCH /api/lignes-budgetaires/{id}/statut} : le motif ne passe jamais par l'URL. */
public record ChangementStatutDTO(
        @NotBlank(message = ErrorMessages.EMPTY_FIELD) String statut,
        String motif) {
}
