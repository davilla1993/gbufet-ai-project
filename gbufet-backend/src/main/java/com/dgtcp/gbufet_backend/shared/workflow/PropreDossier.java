package com.dgtcp.gbufet_backend.shared.workflow;

import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Séparation des tâches : un agent ne valide ni n'approuve un dossier qu'il a lui-même créé.
 *
 * {@code createdBy} est alimenté par l'auditeur JPA avec {@code authentication.getName()} ; la comparaison
 * se fait donc sur la même forme d'identifiant. Un créateur vide (données anciennes) ou « SYSTEM »
 * (opération générée par le système) n'appartient à aucun utilisateur.
 */
public final class PropreDossier {

    private static final String SYSTEME = "SYSTEM";

    private PropreDossier() {
    }

    /**
     * @param message message de refus (format avec la désignation du dossier en argument)
     * @param dossier désignation lisible du dossier
     * @throws BusinessException l'utilisateur courant est le créateur du dossier
     */
    public static void assertPasCreateur(BaseEntity entite, String message, String dossier) {
        String createur = entite.getCreatedBy();
        if (createur == null || createur.isBlank() || SYSTEME.equals(createur)) return;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && createur.equals(auth.getName())) {
            throw new BusinessException(String.format(message, dossier));
        }
    }
}
