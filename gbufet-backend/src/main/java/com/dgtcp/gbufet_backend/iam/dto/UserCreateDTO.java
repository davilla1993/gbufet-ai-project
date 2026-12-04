package com.dgtcp.gbufet_backend.iam.dto;
import com.dgtcp.gbufet_backend.iam.validation.InstitutionalEmail;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Data
public class UserCreateDTO {

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 3, message = ErrorMessages.FIELD_MIN_3_CHARS)
    @Size(max = 20, message = ErrorMessages.USERNAME_TOO_LONG)  // borne de LoginRequestDTO
    private String username;

    @NotBlank(message = ErrorMessages.MATRICULE_REQUIRED)
    @Size(max = 50, message = ErrorMessages.FIELD_TOO_LONG)  // colonne User.matricule
    private String matricule;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 3, message = ErrorMessages.FIELD_MIN_3_CHARS)
    @Size(max = 100, message = ErrorMessages.FIELD_TOO_LONG)  // colonne User.lastName
    private String lastName;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 3, message = ErrorMessages.FIELD_MIN_3_CHARS)
    @Size(max = 150, message = ErrorMessages.FIELD_TOO_LONG)  // colonne User.firstName
    private String firstName;

    @InstitutionalEmail
    private String email;

    @Pattern(regexp = "^(?:\\+228\\s?)?\\d{2}\\s?\\d{2}\\s?\\d{2}\\s?\\d{2}$", message = ErrorMessages.PHONE_INVALID)
    private String phoneNumber;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String postePublicId;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String directionPublicId;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    private String rolePublicId;

    /** Optionnel : délégations accordées dès la création, contrôlées avec le rôle principal. */
    @Size(max = 1, message = ErrorMessages.ADDITIONAL_ROLES_TOO_MANY)
    private java.util.List<@NotBlank(message = ErrorMessages.EMPTY_FIELD) String> additionalRolePublicIds;
}


