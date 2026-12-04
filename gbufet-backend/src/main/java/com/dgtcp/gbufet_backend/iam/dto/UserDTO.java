package com.dgtcp.gbufet_backend.iam.dto;
import com.dgtcp.gbufet_backend.organisation.dto.DirectionDTO;
import com.dgtcp.gbufet_backend.organisation.dto.PosteDTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {
    private String publicId;
    private String username;
    private String matricule;
    private String lastName;
    private String firstName;
    private String email;
    private String phoneNumber;
    private PosteDTO poste;
    private Boolean active;
    /** Verrou temporaire après des mots de passe incorrects (distinct du blocage {@code active}). */
    private Boolean locked;
    private Instant lockedUntil;
    private DirectionDTO direction;
    private RoleDTO role;
    private List<RoleDTO> additionalRoles;
}


