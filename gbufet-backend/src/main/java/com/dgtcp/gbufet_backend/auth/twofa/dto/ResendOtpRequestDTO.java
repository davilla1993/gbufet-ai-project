package com.dgtcp.gbufet_backend.auth.twofa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResendOtpRequestDTO {

    @NotBlank
    @Size(max = 512)
    private String tempToken;
}
