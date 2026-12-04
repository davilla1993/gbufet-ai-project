package com.dgtcp.gbufet_backend.cloture.service;

import com.dgtcp.gbufet_backend.budget.enums.StatutAmenagement;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.AmenagementBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.cloture.dto.DossiersEnCours;
import com.dgtcp.gbufet_backend.compte.repository.OperationCompteRepository;
import com.dgtcp.gbufet_backend.liquidation.repository.LiquidationRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DossiersEnCoursServiceTest {

    private final LigneBudgetaireRepository lignes = mock(LigneBudgetaireRepository.class);
    private final LiquidationRepository liquidations = mock(LiquidationRepository.class);
    private final AmenagementBudgetaireRepository amenagements = mock(AmenagementBudgetaireRepository.class);
    private final OperationCompteRepository operations = mock(OperationCompteRepository.class);
    private final DossiersEnCoursService service = new DossiersEnCoursService(lignes, liquidations, amenagements, operations);

    private static Trimestre t2() {
        Trimestre t = new Trimestre();
        t.setLibelle("T2");
        t.setAnnee(2027);
        return t;
    }

    @Test
    void trimestre_compteLignesLiquidationsDepassementsEtAmenagements_sansLeCompte() {
        Trimestre t = t2();
        when(lignes.countByTrimestreHorsStatuts(t, DossiersEnCoursService.LIGNES_NON_BLOQUANTES)).thenReturn(3L);
        when(liquidations.countByTrimestreHorsStatuts(2, 2027, DossiersEnCoursService.LIQUIDATIONS_HORS_EN_COURS)).thenReturn(4L);
        when(liquidations.countByTrimestreAndStatuts(2, 2027, DossiersEnCoursService.DEPASSEMENTS_EN_ATTENTE)).thenReturn(1L);
        when(amenagements.countByTrimestreAndStatut(t, StatutAmenagement.EN_ATTENTE_OD)).thenReturn(2L);

        DossiersEnCours d = service.pourTrimestre(t);

        assertEquals(new DossiersEnCours(3, 4, 1, 2, 0), d);
        assertEquals(10, d.total());
        assertFalse(d.aucun());
        verifyNoInteractions(operations);
    }

    @Test
    void exercice_compteAussiLesOperationsDuCompte() {
        ExerciceBudgetaire ex = new ExerciceBudgetaire();
        when(lignes.countByExerciceHorsStatuts(ex, DossiersEnCoursService.LIGNES_NON_BLOQUANTES)).thenReturn(1L);
        when(liquidations.countByExerciceHorsStatuts(ex, DossiersEnCoursService.LIQUIDATIONS_HORS_EN_COURS)).thenReturn(2L);
        when(liquidations.countByExerciceAndStatuts(ex, DossiersEnCoursService.DEPASSEMENTS_EN_ATTENTE)).thenReturn(3L);
        when(amenagements.countByExerciceAndStatut(ex, StatutAmenagement.EN_ATTENTE_OD)).thenReturn(4L);
        when(operations.countByExerciceHorsStatuts(ex, DossiersEnCoursService.OPERATIONS_TERMINEES)).thenReturn(5L);

        DossiersEnCours d = service.pourExercice(ex);

        assertEquals(new DossiersEnCours(1, 2, 3, 4, 5), d);
        // Visa « budget » : lignes, liquidations, dépassements, aménagements ; visa « compte » : opérations et dépassements
        assertEquals(10, d.budget());
        assertEquals(8, d.compte());
        assertEquals(15, d.total());
    }

    @Test
    void trimestreSansNumero_refuseAuLieuDeCompterZero() {
        Trimestre t = t2();
        t.setLibelle("Trimestre");

        assertThrows(BusinessException.class, () -> service.pourTrimestre(t));
    }

    @Test
    void rienEnCours() {
        assertTrue(service.pourExercice(new ExerciceBudgetaire()).aucun());
    }
}
