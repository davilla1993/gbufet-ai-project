package com.dgtcp.gbufet_backend.compte.repository;
import com.dgtcp.gbufet_backend.compte.model.CompteReserve;
import com.dgtcp.gbufet_backend.compte.model.OperationCompte;
import com.dgtcp.gbufet_backend.compte.model.TypeOperation;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OperationCompteRepository extends JpaRepository<OperationCompte, Long>,
        JpaSpecificationExecutor<OperationCompte> {

    Optional<OperationCompte> findByPublicId(String publicId);

    boolean existsByCompteReserveAndReportSoldeTrue(CompteReserve compte);

    /** Opérations du compte de l'exercice dont le statut n'est pas dans {@code statuts}. */
    @Query("SELECT COUNT(o) FROM OperationCompte o WHERE o.compteReserve.exercice = :exercice AND o.statutCode NOT IN :statuts")
    long countByExerciceHorsStatuts(@Param("exercice") com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire exercice,
                                   @Param("statuts") java.util.List<String> statuts);

    Page<OperationCompte> findByCompteReserveAndStatutCodeIn(CompteReserve compte, java.util.Collection<String> statutCodes, Pageable pageable);

    @Query("SELECT COALESCE(SUM(o.montant), 0) FROM OperationCompte o WHERE o.compteReserve = :compte AND o.typeOperation = :type AND o.statutCode = 'FR3A'")
    Long sumByType(@Param("compte") CompteReserve compte, @Param("type") TypeOperation type);
}


