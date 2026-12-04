package com.dgtcp.gbufet_backend.budget.repository;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.organisation.model.Direction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LigneBudgetaireRepository extends JpaRepository<LigneBudgetaire, Long> {
    Optional<LigneBudgetaire> findByPublicId(String publicId);

    /** Une ligne rejetée a-t-elle déjà été corrigée ? */
    boolean existsByLigneOrigine(LigneBudgetaire ligneOrigine);

    /** Correction d'une ligne rejetée (au plus une). */
    Optional<LigneBudgetaire> findByLigneOrigine(LigneBudgetaire ligneOrigine);

    /** Corrections des lignes données : paires [publicId de la ligne d'origine, publicId de la correction]. */
    @org.springframework.data.jpa.repository.Query(
            "SELECT l.ligneOrigine.publicId, l.publicId FROM LigneBudgetaire l WHERE l.ligneOrigine IN :origines")
    List<Object[]> findCorrections(@org.springframework.data.repository.query.Param("origines") Collection<LigneBudgetaire> origines);

    /** Origine des lignes de correction données : paires [publicId de la correction, publicId de la ligne d'origine]. */
    @org.springframework.data.jpa.repository.Query(
            "SELECT l.publicId, l.ligneOrigine.publicId FROM LigneBudgetaire l WHERE l IN :corrections")
    List<Object[]> findOrigines(@org.springframework.data.repository.query.Param("corrections") Collection<LigneBudgetaire> corrections);
    List<LigneBudgetaire> findAllByExercice(ExerciceBudgetaire exercice);
    Page<LigneBudgetaire> findAllByExercice(ExerciceBudgetaire exercice, Pageable pageable);
    Page<LigneBudgetaire> findAllByExerciceAndDirection(ExerciceBudgetaire exercice, Direction direction, Pageable pageable);
    List<LigneBudgetaire> findAllByExerciceAndDirection(ExerciceBudgetaire exercice, Direction direction);
    Optional<LigneBudgetaire> findByExerciceAndNomenclatureAndDirection(ExerciceBudgetaire exercice, Nomenclature nomenclature, Direction direction);
    /** Lignes rattachées au trimestre dont le statut n'est pas dans {@code statuts} (dossiers encore en cours). */
    @org.springframework.data.jpa.repository.Query("SELECT COUNT(DISTINCT l) FROM LigneBudgetaire l JOIN l.trimestres t WHERE t = :trimestre AND l.statut.code NOT IN :statuts")
    long countByTrimestreHorsStatuts(@org.springframework.data.repository.query.Param("trimestre") Trimestre trimestre,
                                    @org.springframework.data.repository.query.Param("statuts") List<String> statuts);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(l) FROM LigneBudgetaire l WHERE l.exercice = :exercice AND l.statut.code NOT IN :statuts")
    long countByExerciceHorsStatuts(@org.springframework.data.repository.query.Param("exercice") ExerciceBudgetaire exercice,
                                   @org.springframework.data.repository.query.Param("statuts") List<String> statuts);

    boolean existsByNomenclature(Nomenclature nomenclature);
    boolean existsByDirection(Direction direction);

    @org.springframework.data.jpa.repository.Query("SELECT l FROM LigneBudgetaire l JOIN l.trimestres t WHERE t = :trimestre AND l.statut.code = 'D4A'")
    List<LigneBudgetaire> findAllD4AByTrimestre(@org.springframework.data.repository.query.Param("trimestre") Trimestre trimestre);

    // Candidates au report : lignes validées (D4A) du trimestre de destination. L'activité est comparée
    // ensuite par AmenagementRegles (casse et espaces superflus ignorés), pas dans la requête.
    @org.springframework.data.jpa.repository.Query("SELECT l FROM LigneBudgetaire l JOIN l.trimestres t WHERE l.statut.code = 'D4A' AND l.nomenclature = :nomenclature AND l.direction = :direction AND l.exercice = :exercice AND t = :trimestre ORDER BY l.id")
    List<LigneBudgetaire> findForReport(
        @org.springframework.data.repository.query.Param("nomenclature") Nomenclature nomenclature,
        @org.springframework.data.repository.query.Param("direction") Direction direction,
        @org.springframework.data.repository.query.Param("exercice") ExerciceBudgetaire exercice,
        @org.springframework.data.repository.query.Param("trimestre") Trimestre trimestre
    );

    // Lignes visibles d'un exercice, filtrées ou non sur une direction (direction null = toutes).
    // Les brouillons (D0) sont privés à leur direction : seuls les membres de cette direction
    // (ownDirectionPublicId) les voient, quel que soit le filtre.
    String VISIBLES = "SELECT l FROM LigneBudgetaire l WHERE l.exercice = :exercice"
            + " AND (:direction IS NULL OR l.direction = :direction)"
            + " AND (l.statut.code <> 'D0' OR l.direction.publicId = :ownDirectionPublicId)";

    @org.springframework.data.jpa.repository.Query(VISIBLES)
    Page<LigneBudgetaire> findVisibles(
        @org.springframework.data.repository.query.Param("exercice") ExerciceBudgetaire exercice,
        @org.springframework.data.repository.query.Param("direction") Direction direction,
        @org.springframework.data.repository.query.Param("ownDirectionPublicId") String ownDirectionPublicId,
        Pageable pageable);

    @org.springframework.data.jpa.repository.Query(VISIBLES)
    List<LigneBudgetaire> findVisibles(
        @org.springframework.data.repository.query.Param("exercice") ExerciceBudgetaire exercice,
        @org.springframework.data.repository.query.Param("direction") Direction direction,
        @org.springframework.data.repository.query.Param("ownDirectionPublicId") String ownDirectionPublicId);

    // Sommes : mêmes règles de visibilité que VISIBLES (les D0 des autres directions sont exclus).
    @org.springframework.data.jpa.repository.Query("SELECT SUM(l.montantPrevisionnel) FROM LigneBudgetaire l WHERE (:direction IS NULL OR l.direction = :direction) AND l.exercice = :exercice AND l.statut.code IN :statusCodes AND (l.statut.code <> 'D0' OR l.direction.publicId = :ownDirectionPublicId)")
    Long sumBudgetAnnuel(@org.springframework.data.repository.query.Param("direction") Direction direction, @org.springframework.data.repository.query.Param("exercice") ExerciceBudgetaire exercice, @org.springframework.data.repository.query.Param("statusCodes") List<String> statusCodes, @org.springframework.data.repository.query.Param("ownDirectionPublicId") String ownDirectionPublicId);

    @org.springframework.data.jpa.repository.Query("SELECT SUM(l.montantPrevisionnel) FROM LigneBudgetaire l JOIN l.trimestres t WHERE (:direction IS NULL OR l.direction = :direction) AND l.exercice = :exercice AND t = :trimestre AND l.statut.code IN :statusCodes AND (l.statut.code <> 'D0' OR l.direction.publicId = :ownDirectionPublicId)")
    Long sumBudgetTrimestre(@org.springframework.data.repository.query.Param("direction") Direction direction, @org.springframework.data.repository.query.Param("exercice") ExerciceBudgetaire exercice, @org.springframework.data.repository.query.Param("trimestre") Trimestre trimestre, @org.springframework.data.repository.query.Param("statusCodes") List<String> statusCodes, @org.springframework.data.repository.query.Param("ownDirectionPublicId") String ownDirectionPublicId);
}


