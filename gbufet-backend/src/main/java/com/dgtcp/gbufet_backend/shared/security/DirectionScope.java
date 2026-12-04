package com.dgtcp.gbufet_backend.shared.security;

import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.organisation.model.Direction;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Cloisonnement des données budgétaires par direction, appliqué côté serveur.
 *
 * Un utilisateur portant {@link #ALL_DIRECTIONS} (DAM, ordonnateurs, supervision…) voit
 * et agit sur toutes les directions. Les autres (REF) sont restreints à la
 * direction de leur compte, quel que soit le filtre envoyé par le client.
 */
@Component
@RequiredArgsConstructor
public class DirectionScope {

    public static final String ALL_DIRECTIONS = "scope:all-directions";

    private final UserRepository userRepository;

    public boolean isGlobal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> ALL_DIRECTIONS.equals(a.getAuthority()));
    }

    /**
     * Filtre direction effectif pour une lecture : celui demandé pour un utilisateur global
     * (null = toutes), sinon toujours la direction de l'utilisateur.
     */
    public String resolveFilter(String requestedDirectionPublicId) {
        if (isGlobal()) return requestedDirectionPublicId;
        return currentUserDirectionPublicId();
    }

    /** Refuse (403) l'accès à une ressource rattachée à une autre direction. */
    public void assertCanAccess(Direction direction) {
        if (isGlobal()) return;
        if (direction == null || !direction.getPublicId().equals(currentUserDirectionPublicId())) {
            throw new AccessDeniedException(ErrorMessages.DIRECTION_SCOPE_DENIED);
        }
    }

    /** Direction du compte connecté, ou null s'il n'en a pas (administrateur, auditeur…). */
    public String currentUserDirectionPublicIdOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        return userRepository.findByUsername(auth.getName())
                .map(User::getDirection)
                .map(Direction::getPublicId)
                .orElse(null);
    }

    private String currentUserDirectionPublicId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) throw new AccessDeniedException(ErrorMessages.ACCESS_DENIED);
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new AccessDeniedException(ErrorMessages.ACCESS_DENIED));
        if (user.getDirection() == null) {
            // Sans direction ni périmètre global : on ne voit rien plutôt que tout.
            throw new AccessDeniedException(ErrorMessages.DIRECTION_SCOPE_DENIED);
        }
        return user.getDirection().getPublicId();
    }
}
