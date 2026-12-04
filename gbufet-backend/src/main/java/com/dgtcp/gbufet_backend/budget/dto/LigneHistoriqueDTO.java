package com.dgtcp.gbufet_backend.budget.dto;

import java.time.LocalDateTime;

/**
 * Entrée de l'historique d'une ligne budgétaire ({@code GET /api/lignes-budgetaires/{id}/historique}).
 * Valeurs de la ligne après l'action ; l'écran met en évidence les écarts avec l'entrée précédente.
 */
public record LigneHistoriqueDTO(
        String lignePublicId,
        LocalDateTime date,
        String auteurNom,
        String auteurRole,
        String auteurRoleLibelle,
        String action,
        String actionLibelle,
        String statutAvant,
        String statutApres,
        String statutApresLibelle,
        String nomActivite,
        String imputationCode,
        Double quantite,
        Long prixUnitaire,
        Long montant,
        String trimestres,
        String justification,
        String motif) {
}
