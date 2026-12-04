package com.dgtcp.gbufet_backend.iam.repository;
import com.dgtcp.gbufet_backend.iam.model.Role;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.organisation.model.Direction;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByPublicId(String publicId);
    // Appelé à chaque requête authentifiée : poste, direction et rôles chargés par jointure
    // (une requête au lieu d'une par relation).
    @EntityGraph(attributePaths = {"poste", "direction", "role", "additionalRoles"})
    Optional<User> findByUsername(String username);
    /** Auteurs d'une page du journal d'audit, lus en une requête avec leurs relations. */
    @EntityGraph(attributePaths = {"poste", "direction", "role"})
    List<User> findByUsernameIn(Collection<String> usernames);
    Optional<User> findByEmail(String email);
    Optional<User> findByMatricule(String matricule);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByMatriculeIgnoreCase(String matricule);

    boolean existsByDirection(Direction direction);

    /** Comptes qui détiennent le rôle (principal ou additionnel), dans un ordre stable pour les verrouiller. */
    @Query("select distinct u from User u left join u.additionalRoles ar where u.role = :role or ar = :role order by u.id")
    List<User> findHoldersOfRole(@Param("role") Role role);
}


