package com.dgtcp.gbufet_backend.auth.dto;

import com.dgtcp.gbufet_backend.auth.validation.StrongPassword;
import com.dgtcp.gbufet_backend.auth.validation.PasswordPolicy;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
public class ChangePasswordDTO {

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(max = PasswordPolicy.MAX_LENGTH, message = ErrorMessages.FIELD_TOO_LONG)
    private String currentPassword;

    @StrongPassword
    private String newPassword;
}
