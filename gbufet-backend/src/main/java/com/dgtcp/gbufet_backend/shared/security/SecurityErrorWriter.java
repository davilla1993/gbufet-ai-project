package com.dgtcp.gbufet_backend.shared.security;

import com.dgtcp.gbufet_backend.shared.dto.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Écrit une {@link ErrorResponse} JSON depuis la couche filtre, où le
 * {@code GlobalExceptionHandler} n'intervient pas encore.
 */
@Component
@RequiredArgsConstructor
public class SecurityErrorWriter {

    private final ObjectMapper objectMapper;

    public void write(HttpServletRequest request, HttpServletResponse response,
                      HttpStatus status, String message) throws IOException {
        write(request, response, status, message, null);
    }

    public void write(HttpServletRequest request, HttpServletResponse response,
                      HttpStatus status, String message, String code) throws IOException {
        ErrorResponse error = ErrorResponse.builder()
                .message(message)
                .code(code)
                .status(status.value())
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), error);
    }
}
