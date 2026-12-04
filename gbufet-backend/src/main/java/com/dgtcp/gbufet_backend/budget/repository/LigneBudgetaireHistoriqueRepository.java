package com.dgtcp.gbufet_backend.budget.repository;

import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaireHistorique;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface LigneBudgetaireHistoriqueRepository extends JpaRepository<LigneBudgetaireHistorique, Long> {

    /** Historique de plusieurs lignes (une ligne et celles dont elle est la correction), dans l'ordre chronologique. */
    @Query("SELECT h FROM LigneBudgetaireHistorique h WHERE h.ligne IN :lignes ORDER BY h.dateAction ASC, h.id ASC")
    List<LigneBudgetaireHistorique> findChronologique(@Param("lignes") Collection<LigneBudgetaire> lignes);

    /** Suppression d'une ligne encore en saisie (D0, D1) : son historique part avec elle (trace au journal d'audit). */
    @Modifying
    @Query("DELETE FROM LigneBudgetaireHistorique h WHERE h.ligne = :ligne")
    void deleteByLigne(@Param("ligne") LigneBudgetaire ligne);
}
