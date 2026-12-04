package com.dgtcp.gbufet_backend.compte.dto;

import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CompteReserveDTO {
    private String publicId;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String exercicePublicId;

    private Integer exerciceAnnee;
    private String exerciceLibelle;
    private Long solde;
    private Long totalCredits;
    private Long totalDebits;
}

