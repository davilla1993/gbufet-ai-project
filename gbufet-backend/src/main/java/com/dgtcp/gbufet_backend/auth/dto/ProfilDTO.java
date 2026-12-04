package com.dgtcp.gbufet_backend.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Un profil (rôle) du compte : identifiant, nom technique et libellé affichable. Aucune permission. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProfilDTO {
    private String publicId;
    private String nom;
    private String libelle;
}
