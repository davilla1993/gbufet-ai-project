package com.dgtcp.gbufet_backend.iam.dto;

import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserUpdateDTO {

    @JsonProperty("nom")
    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 3, message = ErrorMessages.FIELD_MIN_3_CHARS)
    @Size(max = 100, message = ErrorMessages.FIELD_TOO_LONG)  // colonne User.lastName
    private String nom;

    @JsonProperty("prenom")
    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(min = 3, message = ErrorMessages.FIELD_MIN_3_CHARS)
    @Size(max = 150, message = ErrorMessages.FIELD_TOO_LONG)  // colonne User.firstName
    private String prenom;

    /** Non modifiable : accepté seulement s'il est identique à l'adresse actuelle, sinon refusé (voir UserService). */
    @JsonProperty("email")
    private String email;

    @JsonProperty("phone_number")
    @Pattern(regexp = "^(?:\\+228\\s?)?\\d{2}\\s?\\d{2}\\s?\\d{2}\\s?\\d{2}$", message = ErrorMessages.PHONE_INVALID)
    private String phoneNumber;

    @JsonProperty("poste_id")
    private String posteId;

    @JsonProperty("direction_id")
    private String directionId;

    /** Optionnel : absent = rôle principal inchangé. */
    @JsonProperty("role_id")
    private String rolePublicId;

    /** Optionnel : absent = rôles additionnels inchangés ; liste vide = tous retirés. */
    @JsonProperty("additional_role_ids")
    @Size(max = 1, message = ErrorMessages.ADDITIONAL_ROLES_TOO_MANY)
    private java.util.List<@NotBlank(message = ErrorMessages.EMPTY_FIELD) String> additionalRolePublicIds;
}

