package com.dgtcp.gbufet_backend.auth.twofa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class VerifyTwoFaRequestDTO {

    @NotBlank
    @Size(max = 512)
    private String tempToken;

    @NotBlank
    @Pattern(regexp = "\\d{6}", message = "Le code doit contenir exactement 6 chiffres")
    private String code;
}