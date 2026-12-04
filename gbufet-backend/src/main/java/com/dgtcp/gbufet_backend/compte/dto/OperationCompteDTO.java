package com.dgtcp.gbufet_backend.compte.dto;
import com.dgtcp.gbufet_backend.compte.model.TypeOperation;

import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import com.dgtcp.gbufet_backend.shared.json.MontantEntierDeserializer;
import lombok.*;
import tools.jackson.databind.annotation.JsonDeserialize;
import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class OperationCompteDTO {
    private String publicId;
    private String compteReservePublicId;
    @NotNull(message = ErrorMessages.OPERATION_TYPE_REQUIRED)
    private TypeOperation typeOperation;

    @NotNull(message = ErrorMessages.MONTANT_REQUIRED)
    @Positive(message = ErrorMessages.MONTANT_MUST_BE_POSITIVE)
    @JsonDeserialize(using = MontantEntierDeserializer.class)
    private Long montant;

    @NotBlank(message = ErrorMessages.LIBELLE_REQUIRED)
    @Size(max = 300, message = ErrorMessages.LIBELLE_TOO_LONG)
    private String libelle;

    @Size(max = 100, message = ErrorMessages.REFERENCE_TOO_LONG)
    private String reference;
    private LocalDate dateOperation;
    private Long soldeAvant;
    private Long soldeApres;
    private String statutCode;
    private String motifRejet;
    /**
     * Lecture seule : fixé par le serveur au débit d'une liquidation autorisée par le TGE.
     * Type objet : l'écran n'envoie pas ce champ, et Jackson refuse un primitif absent.
     */
    private Boolean depassementAutorise;
}


