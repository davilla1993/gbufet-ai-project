package com.dgtcp.gbufet_backend.cloture.dto;

import com.dgtcp.gbufet_backend.budget.enums.ExerciceStatus;

import java.util.List;

/**
 * État d'un exercice et de ses trimestres au regard de leur clôture (écran « Clôtures »).
 *
 * @param blocages  raisons pour lesquelles la clôture de l'exercice serait refusée (vide : clôture possible)
 */
public record EtatClotureDTO(String exercicePublicId, Integer annee, String libelle, ExerciceStatus statut,
                             DossiersEnCours dossiers, VisaClotureDTO visaBudget, VisaClotureDTO visaCompte,
                             List<String> blocages, List<EtatTrimestreDTO> trimestres) {
}
