package com.dgtcp.gbufet_backend.cloture.dto;

import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;

import java.util.List;

/**
 * État d'un trimestre au regard de sa clôture.
 *
 * @param visa      visa « budget » du CDFM, null s'il n'est pas posé
 * @param blocages  raisons pour lesquelles la clôture serait refusée (vide : clôture possible) ;
 *                  renseigné seulement pour un trimestre ouvert
 */
public record EtatTrimestreDTO(String publicId, String libelle, TrimestreStatut statut,
                               DossiersEnCours dossiers, VisaClotureDTO visa, List<String> blocages) {
}
