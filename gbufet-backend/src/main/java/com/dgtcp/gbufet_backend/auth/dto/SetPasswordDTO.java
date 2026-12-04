package com.dgtcp.gbufet_backend.auth.dto;

import com.dgtcp.gbufet_backend.auth.validation.StrongPassword;
import lombok.Data;

@Data
public class SetPasswordDTO {

    @StrongPassword
    private String newPassword;
}
