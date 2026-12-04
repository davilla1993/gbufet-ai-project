package com.dgtcp.gbufet_backend.budget.repository;
import com.dgtcp.gbufet_backend.budget.enums.ExerciceStatus;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ExerciceBudgetaireRepository extends JpaRepository<ExerciceBudgetaire, Long> {
    Optional<ExerciceBudgetaire> findByPublicId(String publicId);
    Optional<ExerciceBudgetaire> findByAnnee(Integer annee);
    Optional<ExerciceBudgetaire> findByStatut(ExerciceStatus statut);

    /** Exercice de l'année la plus récente. */
    Optional<ExerciceBudgetaire> findTopByOrderByAnneeDesc();
}


