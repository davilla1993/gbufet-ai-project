package com.dgtcp.gbufet_backend.nomenclature.dto;
import com.dgtcp.gbufet_backend.nomenclature.enums.NomenclatureVersionStatut;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;

import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NomenclatureVersionDTO {
    private String publicId;
    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String code;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 3, message = ErrorMessages.FIELD_MIN_3_CHARS)
    private String libelle;
    private NomenclatureVersionStatut statut;
    /** Lecture seule. Type objet : l'écran n'envoie pas ce champ, et Jackson refuse un primitif absent. */
    private Long nombreElements;
}


