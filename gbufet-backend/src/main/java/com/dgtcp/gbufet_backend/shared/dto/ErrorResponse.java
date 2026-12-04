package com.dgtcp.gbufet_backend.shared.dto;

import com.dgtcp.gbufet_backend.shared.logging.RequestIdFilter;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.slf4j.MDC;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {
    private String message;
    /** Code machine optionnel, pour les erreurs que le frontend traite spécifiquement (cf. ErrorCodes). */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String code;
    private int status;
    private LocalDateTime timestamp;
    private String path;
    private Map<String, String> errors;
    /** Référence de la requête (RequestIdFilter), à communiquer au support : retrouve les logs. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Builder.Default
    private String requestId = MDC.get(RequestIdFilter.MDC_KEY);
}

