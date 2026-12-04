package com.dgtcp.gbufet_backend.budget.repository;
import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TrimestreRepository extends JpaRepository<Trimestre, Long> {
    Optional<Trimestre> findByPublicId(String publicId);
    Optional<Trimestre> findByLibelleAndAnnee(String libelle, Integer annee);
    java.util.List<Trimestre> findAllByAnneeOrderByLibelleAsc(Integer annee);
    boolean existsByAnneeAndStatut(Integer annee, TrimestreStatut statut);
}


