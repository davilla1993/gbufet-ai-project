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
public class DirectionDTO {
    private String publicId;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String code;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 3, message = ErrorMessages.FIELD_MIN_3_CHARS)
    private String name;

    private Boolean active;
}

