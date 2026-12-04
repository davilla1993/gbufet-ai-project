package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.organisation.model.Direction;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AmenagementReglesTest {

    private static final Trimestre T1 = trimestre("T1");
    private static final Trimestre T2 = trimestre("T2");

    private static Trimestre trimestre(String id) {
        Trimestre t = new Trimestre();
        t.setPublicId(id);
        return t;
    }

    private static Trimestre trimestreCloture(String libelle) {
        Trimestre t = trimestre(libelle);
        t.setLibelle(libelle);
        t.setStatut(TrimestreStatut.CLOTURE);
        return t;
    }

    private static LigneBudgetaire ligne(String compte, String direction, String activite, Trimestre... trimestres) {
        Nomenclature n = new Nomenclature();
        n.setPublicId(compte);
        Direction d = new Direction();
        d.setPublicId(direction);
        return LigneBudgetaire.builder()
                .nomenclature(n)
                .direction(d)
                .nomActivite(activite)
                .trimestres(new HashSet<>(Arrays.asList(trimestres)))
                .build();
    }

    // ── Virement de crédit ────────────────────────────────

    @Test
    void virementEntreDirectionsDifferentesSurLeMemeCompte() {
        assertDoesNotThrow(() -> AmenagementRegles.verifierVirementCredit(
                ligne("2131", "DI", "Logiciel", T1), ligne("2131", "DAF", "Logiciel", T1)));
    }

    @Test
    void virementEntreComptesDifferentsDUneMemeDirection() {
        assertDoesNotThrow(() -> AmenagementRegles.verifierVirementCredit(
                ligne("6231", "DI", "Formation", T1), ligne("2441", "DI", "Mobilier de bureau", T1)));
    }

    @Test
    void virementEntreActivitesDifferentesDuMemeCompte() {
        assertDoesNotThrow(() -> AmenagementRegles.verifierVirementCredit(
                ligne("2131", "DI", "Logiciel SODIGER", T1), ligne("2131", "DI", "Logiciel paie", T1)));
    }

    @Test
    void virementRefuseAuSeinDUneMemeLigneMemeAvecCasseEtEspacesDifferents() {
        BusinessException e = assertThrows(BusinessException.class, () -> AmenagementRegles.verifierVirementCredit(
                ligne("2131", "DI", "Logiciel SODIGER", T1), ligne("2131", "DI", "  logiciel   sodiger ", T2)));
        assertEquals(ErrorMessages.VIREMENT_MEME_LIGNE, e.getMessage());
    }

    @Test
    void virementVersUneLigneDUnTrimestreClotureRefuse() {
        BusinessException e = assertThrows(BusinessException.class, () -> AmenagementRegles.verifierVirementCredit(
                ligne("2131", "DI", "Logiciel", T2), ligne("2441", "DI", "Mobilier", trimestreCloture("T1"))));
        assertEquals(String.format(ErrorMessages.VIREMENT_TRIMESTRE_CLOTURE, "T1"), e.getMessage());
    }

    @Test
    void virementDepuisUneLigneDUnTrimestreClotureAccepte() {
        assertDoesNotThrow(() -> AmenagementRegles.verifierVirementCredit(
                ligne("2131", "DI", "Logiciel", trimestreCloture("T1")), ligne("2441", "DI", "Mobilier", T2)));
    }

    // ── Réaffectation trimestrielle ───────────────────────

    @Test
    void reaffectationVersUnTrimestreClotureRefusee() {
        BusinessException e = assertThrows(BusinessException.class, () -> AmenagementRegles.verifierReaffectation(
                ligne("2131", "DI", "Logiciel", T2), ligne("2131", "DI", "Logiciel", trimestreCloture("T1"))));
        assertEquals(String.format(ErrorMessages.REAFFECTATION_TRIMESTRE_CLOTURE, "T1"), e.getMessage());
    }

    @Test
    void reaffectationEntreTrimestresDUneMemeLigne() {
        assertDoesNotThrow(() -> AmenagementRegles.verifierReaffectation(
                ligne("2131", "DI", "Logiciel", T1), ligne("2131", "DI", "Logiciel", T2)));
    }

    @Test
    void reaffectationRefuseeEntreActivitesDifferentes() {
        BusinessException e = assertThrows(BusinessException.class, () -> AmenagementRegles.verifierReaffectation(
                ligne("2131", "DI", "Logiciel SODIGER", T1), ligne("2131", "DI", "Logiciel paie", T2)));
        assertEquals(ErrorMessages.REAFFECTATION_LIGNES_DIFFERENTES, e.getMessage());
    }

    @Test
    void reaffectationRefuseeEntreDirectionsDifferentes() {
        assertThrows(BusinessException.class, () -> AmenagementRegles.verifierReaffectation(
                ligne("2131", "DI", "Logiciel", T1), ligne("2131", "DAF", "Logiciel", T2)));
    }

    @Test
    void reaffectationRefuseeSurLesMemesTrimestres() {
        BusinessException e = assertThrows(BusinessException.class, () -> AmenagementRegles.verifierReaffectation(
                ligne("2131", "DI", "Logiciel", T1, T2), ligne("2131", "DI", "Logiciel", T2, T1)));
        assertEquals(ErrorMessages.REAFFECTATION_MEMES_TRIMESTRES, e.getMessage());
    }
}
