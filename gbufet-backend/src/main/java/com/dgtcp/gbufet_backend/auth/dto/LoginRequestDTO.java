package com.dgtcp.gbufet_backend.auth.dto;

import com.dgtcp.gbufet_backend.auth.validation.PasswordPolicy;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginRequestDTO {
    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(max = 20, message = ErrorMessages.USERNAME_TOO_LONG)
    private String username;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(max = PasswordPolicy.MAX_LENGTH, message = ErrorMessages.FIELD_TOO_LONG)
    private String password;
}

