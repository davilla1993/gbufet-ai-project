package com.dgtcp.gbufet_backend.liquidation.dto;

import com.dgtcp.gbufet_backend.liquidation.model.TypeLiquidation;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.dgtcp.gbufet_backend.shared.json.MontantEntierDeserializer;
import lombok.*;
import tools.jackson.databind.annotation.JsonDeserialize;
import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class LiquidationDTO {
    private String publicId;
    private String reference;

    // Statut du circuit de validation (C1 à C4B)
    private String statutCode;
    private String statutLibelle;
    private String motifRejet;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String lignePublicId;
    
    private String ligneCode;
    private String ligneLibelle;
    private String directionCode;

    @NotNull(message = ErrorMessages.EMPTY_FIELD)
    private TypeLiquidation typeLiquidation;

    @NotNull(message = ErrorMessages.MONTANT_REQUIRED)
    @Min(value = 1, message = ErrorMessages.INVALID_INPUT)
    @JsonDeserialize(using = MontantEntierDeserializer.class)
    private Long montant;
    
    private String prestairePublicId;
    private String prestaireNom;         // displayName retourné en lecture
    @Size(max = 300, message = ErrorMessages.BENEFICIAIRE_TOO_LONG)
    private String beneficiaire;         // obligatoire si DEPENSE_INTERNE
    @Size(max = 150, message = ErrorMessages.OBJET_TOO_LONG)
    private String objet;                // obligatoire si PRESTATION_EXTERNE
    @Size(max = 255, message = ErrorMessages.PIECE_TOO_LONG)
    private String numeroBonCommande;
    @Size(max = 255, message = ErrorMessages.PIECE_TOO_LONG)
    private String numeroBonLivraison;
    @Size(max = 255, message = ErrorMessages.PIECE_TOO_LONG)
    private String numeroFacture;
    @Size(max = 255, message = ErrorMessages.PIECE_TOO_LONG)
    private String autrePiece;
    private Integer trimestre;
    private LocalDate dateLiquidation;
    @Size(max = 2000, message = ErrorMessages.OBSERVATION_TOO_LONG)
    private String observation;

    // Infos complémentaires retournées
    private Long disponibleAvant;
    private Long disponibleApres;
}


