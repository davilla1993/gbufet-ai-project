package com.dgtcp.gbufet_backend.organisation.dto;

import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PosteDTO {
    private String publicId;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String code;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 2, message = "Le champ doit contenir au moins 2 caractères.")
    private String name;

    private String description;
    private Boolean active;
}

