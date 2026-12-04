package com.dgtcp.gbufet_backend.iam.dto;

/**
 * Filtres de la liste des utilisateurs (écran Utilisateurs). Tous facultatifs.
 *
 * @param search            texte cherché dans le nom, le prénom, l'identifiant, le matricule et l'email
 * @param rolePublicId      rôle principal ou additionnel (délégation)
 * @param directionPublicId direction de rattachement
 * @param etat              {@link Etat}
 */
public record UserFilter(String search, String rolePublicId, String directionPublicId, Etat etat) {

    public enum Etat { ACTIF, DESACTIVE, VERROUILLE }
}
