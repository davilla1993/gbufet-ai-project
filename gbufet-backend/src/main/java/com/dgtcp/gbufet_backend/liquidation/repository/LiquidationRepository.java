package com.dgtcp.gbufet_backend.liquidation.repository;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.liquidation.model.Liquidation;
import com.dgtcp.gbufet_backend.prestataire.model.Prestataire;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LiquidationRepository extends JpaRepository<Liquidation, Long>, JpaSpecificationExecutor<Liquidation> {
    Optional<Liquidation> findByPublicId(String publicId);
    List<Liquidation> findAllByLigneBudgetaireOrderByDateLiquidationDesc(LigneBudgetaire ligne);

    @Query("SELECT liq FROM Liquidation liq WHERE liq.ligneBudgetaire.exercice.publicId = :exerciceId ORDER BY liq.dateLiquidation DESC")
    Page<Liquidation> findAllByExercice(@Param("exerciceId") String exerciceId, Pageable pageable);

    Page<Liquidation> findAllByOrderByDateLiquidationDesc(Pageable pageable);

    @Query("SELECT liq FROM Liquidation liq WHERE liq.statut.code = :statutCode AND liq.ligneBudgetaire.exercice.publicId = :exerciceId ORDER BY liq.dateLiquidation DESC")
    Page<Liquidation> findByStatutAndExercice(@Param("statutCode") String statutCode, @Param("exerciceId") String exerciceId, Pageable pageable);

    @Query("SELECT liq FROM Liquidation liq WHERE liq.statut.code = :statutCode ORDER BY liq.dateLiquidation DESC")
    Page<Liquidation> findByStatut(@Param("statutCode") String statutCode, Pageable pageable);

    /** Dossiers d'un trimestre dont le statut est dans {@code statuts}. */
    @Query("SELECT COUNT(liq) FROM Liquidation liq WHERE liq.trimestre = :trimestre AND liq.ligneBudgetaire.exercice.annee = :annee AND liq.statut.code IN :statuts")
    long countByTrimestreAndStatuts(@Param("trimestre") Integer trimestre, @Param("annee") Integer annee, @Param("statuts") List<String> statuts);

    @Query("SELECT COUNT(liq) FROM Liquidation liq WHERE liq.ligneBudgetaire.exercice = :exercice AND liq.statut.code IN :statuts")
    long countByExerciceAndStatuts(@Param("exercice") ExerciceBudgetaire exercice, @Param("statuts") List<String> statuts);

    /** Dossiers d'un trimestre dont le statut n'est pas dans {@code statuts}. */
    @Query("SELECT COUNT(liq) FROM Liquidation liq WHERE liq.trimestre = :trimestre AND liq.ligneBudgetaire.exercice.annee = :annee AND liq.statut.code NOT IN :statuts")
    long countByTrimestreHorsStatuts(@Param("trimestre") Integer trimestre, @Param("annee") Integer annee, @Param("statuts") List<String> statuts);

    @Query("SELECT COUNT(liq) FROM Liquidation liq WHERE liq.ligneBudgetaire.exercice = :exercice AND liq.statut.code NOT IN :statuts")
    long countByExerciceHorsStatuts(@Param("exercice") ExerciceBudgetaire exercice, @Param("statuts") List<String> statuts);

    @Query("SELECT liq.reference FROM Liquidation liq WHERE liq.ligneBudgetaire.exercice.publicId = :exerciceId")
    List<String> findReferencesByExercice(@Param("exerciceId") String exerciceId);

    /** Le prestataire porte-t-il au moins un dossier (brouillon compris) ? */
    boolean existsByPrestataire(Prestataire prestataire);

    /** Le prestataire porte-t-il un dossier hors des statuts donnés (ex. hors C1 : dossier soumis) ? */
    boolean existsByPrestataireAndStatutCodeNot(Prestataire prestataire, String statutCode);
}
