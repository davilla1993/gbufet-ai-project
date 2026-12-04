package com.dgtcp.gbufet_backend.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthResponseDTO {
    private String publicId;
    private String username;
    private String firstName;
    private String lastName;
    private String email;
    private String role;
    /** Profil actif (celui du jeton) et profils activables : principal et additionnel actif éventuel. */
    private ProfilDTO profilActif;
    private List<ProfilDTO> profilsDisponibles;
    private String directionPublicId;
    private String directionCode;
    private String directionName;
    private String matricule;
    private String phoneNumber;
    private String posteLibelle;
    private List<String> permissions;
    private Boolean firstLogin;
}
