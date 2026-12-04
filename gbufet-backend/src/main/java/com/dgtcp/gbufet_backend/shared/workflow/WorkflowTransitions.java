package com.dgtcp.gbufet_backend.shared.workflow;

import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Table des transitions d'un circuit de validation (statut source → statut cible),
 * chaque transition déclarant les permissions TOUTES requises pour l'effectuer.
 *
 * Garantit la séparation des rôles côté serveur : l'acteur est vérifié en plus
 * du graphe d'états, indépendamment du @PreAuthorize de l'endpoint.
 */
public final class WorkflowTransitions {

    private final Map<String, Set<String>> requiredAuthorities;
    private final Set<String> motifRequiredTargets;

    private WorkflowTransitions(Map<String, Set<String>> requiredAuthorities, Set<String> motifRequiredTargets) {
        this.requiredAuthorities  = Map.copyOf(requiredAuthorities);
        this.motifRequiredTargets = Set.copyOf(motifRequiredTargets);
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * @throws BusinessException     transition inexistante dans le circuit, ou motif manquant
     * @throws AccessDeniedException l'utilisateur courant n'a pas les permissions requises
     */
    public void check(String from, String to, String motif) {
        Set<String> required = requiredAuthorities.get(key(from, to));
        if (required == null) {
            throw new TransitionInterditeException(String.format(ErrorMessages.STATUT_TRANSITION_FORBIDDEN, from, to));
        }
        if (!currentAuthorities().containsAll(required)) {
            throw new TransitionNonHabiliteeException(String.format(ErrorMessages.STATUT_TRANSITION_NOT_ALLOWED_FOR_USER, from, to));
        }
        if (motifRequiredTargets.contains(to) && (motif == null || motif.isBlank())) {
            throw new BusinessException(ErrorMessages.MOTIF_REJET_REQUIRED);
        }
    }

    private static Set<String> currentAuthorities() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return Set.of();
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }

    private static String key(String from, String to) {
        return from + "->" + to;
    }

    public static final class Builder {
        private final Map<String, Set<String>> requiredAuthorities = new HashMap<>();
        private final Set<String> motifRequiredTargets = new HashSet<>();

        public Builder allow(String from, String to, String... authorities) {
            requiredAuthorities.put(key(from, to), Set.of(authorities));
            return this;
        }

        public Builder motifRequiredFor(String... targets) {
            motifRequiredTargets.addAll(Set.of(targets));
            return this;
        }

        public WorkflowTransitions build() {
            return new WorkflowTransitions(requiredAuthorities, motifRequiredTargets);
        }
    }
}
