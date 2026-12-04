package com.dgtcp.gbufet_backend.budget.dto;
import com.dgtcp.gbufet_backend.budget.enums.ExerciceStatus;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExerciceBudgetaireDTO {
    private String publicId;

    @NotNull(message = ErrorMessages.EMPTY_FIELD)
    @Min(value = 2024, message = "L'année de l'exercice doit être supérieure ou égale à 2024.")
    private Integer annee;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 3, message = ErrorMessages.FIELD_MIN_3_CHARS)
    @Size(max = 100, message = ErrorMessages.LIBELLE_EXERCICE_TOO_LONG)
    private String libelle;

    private ExerciceStatus statut;
    private LocalDate dateOuverture;
    private LocalDate dateCloture;
    private String referencePublicId;
    // Boolean (et non boolean) : Jackson 3 refuse null sur un primitif, or le champ est absent des requêtes
    private Boolean saisieOuverte;
}


