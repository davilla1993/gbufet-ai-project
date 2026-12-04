package com.dgtcp.gbufet_backend.nomenclature.dto;

import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NomenclatureDTO {
    private String publicId;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(max = 20, message = "Le code ne doit pas dépasser 20 caractères")
    private String code;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 3, message = ErrorMessages.FIELD_MIN_3_CHARS)
    private String libelle;

    @NotNull(message = ErrorMessages.EMPTY_FIELD)
    @Min(value = 1, message = ErrorMessages.NOMENCLATURE_NIVEAU_MAX)
    @Max(value = 3, message = ErrorMessages.NOMENCLATURE_NIVEAU_MAX)
    private Integer niveau;
    private String parentPublicId;
    private String versionPublicId;
}


