package com.dgtcp.gbufet_backend.auth.twofa.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MfaRequiredDTO {
    private final boolean requiresMfa = true;
    private String tempToken;
    private String maskedEmail;
    private int    ttlMinutes;
    /** Délai minimum avant de pouvoir demander un nouveau code. */
    private int    resendCooldownSeconds;
}