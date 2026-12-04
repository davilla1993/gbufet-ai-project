package com.dgtcp.gbufet_backend.shared.workflow;

import org.springframework.security.access.AccessDeniedException;

/**
 * Transition du circuit refusée à l'utilisateur courant (403). Déjà tracée, avec le dossier, par
 * {@link TransitionAuditor} : le gestionnaire d'exceptions ne la journalise pas une seconde fois.
 */
public class TransitionNonHabiliteeException extends AccessDeniedException {
    public TransitionNonHabiliteeException(String message) {
        super(message);
    }
}
