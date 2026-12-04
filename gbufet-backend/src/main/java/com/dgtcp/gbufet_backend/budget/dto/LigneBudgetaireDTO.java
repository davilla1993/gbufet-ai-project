package com.dgtcp.gbufet_backend.budget.dto;

import com.dgtcp.gbufet_backend.nomenclature.dto.NomenclatureDTO;
import com.dgtcp.gbufet_backend.organisation.dto.DirectionDTO;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LigneBudgetaireDTO {
    private String publicId;
    
    @NotNull(message = ErrorMessages.EMPTY_FIELD)
    private NomenclatureDTO nomenclature;
    
    @NotNull(message = ErrorMessages.EMPTY_FIELD)
    private DirectionDTO direction;
    
    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String exercicePublicId;
    
    @Min(value = 0, message = ErrorMessages.INVALID_INPUT)
    private Double quantite;
    
    @Min(value = 0, message = ErrorMessages.INVALID_INPUT)
    private Long prixUnitaire;
    
    private Long montantPrevisionnel; // ignoré en écriture : recalculé = quantite × prixUnitaire
    private Long montantExecute;
    /** Prévisionnel à l'adoption (lecture seule) ; null avant adoption. Aménagements = actuel − initial. */
    private Long montantInitial;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 10, message = ErrorMessages.JUSTIFICATION_MIN_10_CHARS)
    @Size(max = 500, message = "La justification ne doit pas dépasser 500 caractères.")
    private String justification;
    
    private String motifRejet;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 3, message = ErrorMessages.FIELD_MIN_3_CHARS)
    @Size(max = 255, message = ErrorMessages.NOM_ACTIVITE_TOO_LONG)
    private String nomActivite;
    
    private Boolean isHorsBudget;
    private List<String> trimestrePublicIds;
    /** Lecture seule : trimestres de la ligne (libellé, statut), triés. Ignoré en écriture. */
    private List<TrimestreDTO> trimestres;

    private Long totalExecutions;
    private Long disponible;
    
    private BudgetStatusDTO statut;

    /** Lecture seule : ligne rejetée dont celle-ci est la correction. */
    private String ligneOriginePublicId;

    /** Lecture seule : correction de cette ligne rejetée, si elle a été corrigée. */
    private String correctionPublicId;
}


