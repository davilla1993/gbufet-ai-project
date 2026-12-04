package com.dgtcp.gbufet_backend.budget.dto;

import com.dgtcp.gbufet_backend.budget.enums.StatutAmenagement;
import com.dgtcp.gbufet_backend.budget.enums.TypeAmenagement;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import com.dgtcp.gbufet_backend.shared.util.Limites;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AmenagementBudgetaireDTO {

    private String publicId;

    @NotNull(message = ErrorMessages.EMPTY_FIELD)
    private TypeAmenagement type;
    private StatutAmenagement statut;

    // Inputs (création) ; pas de plafond de montant (décision métier), seul un montant positif est exigé
    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String sourcePublicId;
    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String ciblePublicId;
    @Min(value = 1, message = ErrorMessages.MONTANT_MUST_BE_POSITIVE)
    private Long montant;
    @Min(value = 0, message = ErrorMessages.QUANTITES_VIREMENT_INVALIDES)
    private Double nouvelleQuantiteSource;
    @Min(value = 0, message = ErrorMessages.QUANTITES_VIREMENT_INVALIDES)
    private Double nouvelleQuantiteCible;

    // Input (rejet uniquement)
    @Size(max = Limites.MOTIF_MAX, message = ErrorMessages.FIELD_TOO_LONG)
    private String motifRejet;

    // Outputs (affichage)
    private LigneBudgetaireDTO sourceLigne;
    private LigneBudgetaireDTO cibleLigne;
    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String exercicePublicId;
    private String soumisParNom;
    private LocalDateTime createdAt;
}