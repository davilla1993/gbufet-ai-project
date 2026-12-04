package com.dgtcp.gbufet_backend.auth.dto;

import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChangeProfilDTO {

    /** publicId (UUID) du profil demandé ; contrôlé ensuite contre les profils réellement détenus. */
    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(max = 64, message = ErrorMessages.FIELD_TOO_LONG)
    private String profilPublicId;
}
