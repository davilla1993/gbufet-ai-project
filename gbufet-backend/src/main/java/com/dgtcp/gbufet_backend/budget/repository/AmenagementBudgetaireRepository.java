package com.dgtcp.gbufet_backend.budget.repository;

import com.dgtcp.gbufet_backend.budget.enums.StatutAmenagement;
import com.dgtcp.gbufet_backend.budget.enums.TypeAmenagement;
import com.dgtcp.gbufet_backend.budget.model.AmenagementBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AmenagementBudgetaireRepository extends JpaRepository<AmenagementBudgetaire, Long> {

    Optional<AmenagementBudgetaire> findByPublicId(String publicId);

    long countByExerciceAndStatut(ExerciceBudgetaire exercice, StatutAmenagement statut);

    /** Aménagements dont la ligne source ou la ligne cible est rattachée au trimestre. */
    @org.springframework.data.jpa.repository.Query("SELECT COUNT(a) FROM AmenagementBudgetaire a WHERE a.statut = :statut AND "
            + "(:trimestre MEMBER OF a.sourceLigne.trimestres OR :trimestre MEMBER OF a.cibleLigne.trimestres)")
    long countByTrimestreAndStatut(@org.springframework.data.repository.query.Param("trimestre") com.dgtcp.gbufet_backend.budget.model.Trimestre trimestre,
                                   @org.springframework.data.repository.query.Param("statut") StatutAmenagement statut);

    Page<AmenagementBudgetaire> findByExerciceOrderByCreatedAtDesc(ExerciceBudgetaire exercice, Pageable pageable);

    Page<AmenagementBudgetaire> findByExerciceAndStatutOrderByCreatedAtDesc(
            ExerciceBudgetaire exercice, StatutAmenagement statut, Pageable pageable);

    Page<AmenagementBudgetaire> findByExerciceAndTypeOrderByCreatedAtDesc(
            ExerciceBudgetaire exercice, TypeAmenagement type, Pageable pageable);

    Page<AmenagementBudgetaire> findByExerciceAndTypeAndStatutOrderByCreatedAtDesc(
            ExerciceBudgetaire exercice, TypeAmenagement type, StatutAmenagement statut, Pageable pageable);
}