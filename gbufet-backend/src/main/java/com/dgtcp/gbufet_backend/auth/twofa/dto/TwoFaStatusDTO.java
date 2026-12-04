package com.dgtcp.gbufet_backend.auth.twofa.dto;

import lombok.Builder;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Builder
public class TwoFaStatusDTO {
    @NotNull
    private Boolean enabled;
}