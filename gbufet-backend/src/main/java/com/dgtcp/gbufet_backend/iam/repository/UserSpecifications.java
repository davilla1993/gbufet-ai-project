package com.dgtcp.gbufet_backend.iam.repository;

import com.dgtcp.gbufet_backend.iam.dto.UserFilter;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.shared.util.LikeEscaper;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Critères de recherche de la liste des utilisateurs (hors comptes supprimés). */
public final class UserSpecifications {

    private UserSpecifications() {}

    public static Specification<User> matching(UserFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("deleted")));

            if (hasText(filter.search())) {
                String pattern = LikeEscaper.contains(filter.search());
                char esc = LikeEscaper.ESCAPE;
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("lastName")), pattern, esc),
                        cb.like(cb.lower(root.get("firstName")), pattern, esc),
                        cb.like(cb.lower(root.get("username")), pattern, esc),
                        cb.like(cb.lower(root.get("matricule")), pattern, esc),
                        cb.like(cb.lower(root.get("email")), pattern, esc)));
            }
            if (hasText(filter.rolePublicId())) {
                predicates.add(cb.or(
                        cb.equal(root.get("role").get("publicId"), filter.rolePublicId()),
                        hasAdditionalRole(root, query, cb, filter.rolePublicId())));
            }
            if (hasText(filter.directionPublicId())) {
                predicates.add(cb.equal(root.get("direction").get("publicId"), filter.directionPublicId()));
            }
            if (filter.etat() != null) {
                predicates.add(switch (filter.etat()) {
                    case ACTIF      -> cb.isTrue(root.get("active"));
                    case DESACTIVE  -> cb.isFalse(root.get("active"));
                    case VERROUILLE -> cb.greaterThan(root.get("lockedUntil"), Instant.now());
                });
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /** Sous-requête plutôt que jointure : pas de doublon dans la page quand un compte a plusieurs rôles. */
    private static Predicate hasAdditionalRole(Root<User> root, CriteriaQuery<?> query, CriteriaBuilder cb,
                                               String rolePublicId) {
        Subquery<Long> sub = query.subquery(Long.class);
        Root<User> user = sub.from(User.class);
        Join<User, Role> role = user.join("additionalRoles");
        sub.select(user.get("id"))
                .where(cb.equal(user, root), cb.equal(role.get("publicId"), rolePublicId));
        return cb.exists(sub);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
