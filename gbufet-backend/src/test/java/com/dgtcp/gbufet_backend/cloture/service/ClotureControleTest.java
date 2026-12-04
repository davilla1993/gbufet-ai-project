package com.dgtcp.gbufet_backend.cloture.service;

import com.dgtcp.gbufet_backend.audit.service.RefusAuditRecorder;
import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.TrimestreRepository;
import com.dgtcp.gbufet_backend.cloture.dto.DossiersEnCours;
import com.dgtcp.gbufet_backend.cloture.enums.CibleCloture;
import com.dgtcp.gbufet_backend.cloture.enums.NatureVisa;
import com.dgtcp.gbufet_backend.cloture.model.VisaCloture;
import com.dgtcp.gbufet_backend.cloture.repository.VisaClotureRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Conditions d'une clôture : visas requis et plus aucun dossier en cours. */
class ClotureControleTest {

    private static final DossiersEnCours RIEN = new DossiersEnCours(0, 0, 0, 0, 0);

    private final VisaClotureRepository visas = mock(VisaClotureRepository.class);
    private final DossiersEnCoursService dossiers = mock(DossiersEnCoursService.class);
    private final TrimestreRepository trimestres = mock(TrimestreRepository.class);
    private final RefusAuditRecorder refus = mock(RefusAuditRecorder.class);
    private final ClotureControle controle = new ClotureControle(visas, dossiers, trimestres, refus);

    private static Trimestre trimestre(String libelle, TrimestreStatut statut) {
        Trimestre t = new Trimestre();
        t.setPublicId(libelle);
        t.setLibelle(libelle);
        t.setAnnee(2027);
        t.setStatut(statut);
        return t;
    }

    private static ExerciceBudgetaire exercice() {
        ExerciceBudgetaire e = new ExerciceBudgetaire();
        e.setPublicId("EX");
        e.setAnnee(2027);
        return e;
    }

    private void visa(CibleCloture cible, String id, NatureVisa nature) {
        when(visas.existsByCibleTypeAndCiblePublicIdAndNature(cible, id, nature)).thenReturn(true);
    }

    // ── Trimestre ─────────────────────────────────────────

    @Test
    void trimestre_sansVisa_refuse() {
        Trimestre t1 = trimestre("T1", TrimestreStatut.OUVERT);
        when(dossiers.pourTrimestre(t1)).thenReturn(RIEN);

        BusinessException e = assertThrows(BusinessException.class, () -> controle.assertTrimestreCloturable(t1));

        assertEquals(String.format(ErrorMessages.CLOTURE_VISA_BUDGET_MANQUANT, "le trimestre T1"), e.getMessage());
    }

    @Test
    void trimestre_viseMaisDossierApparuDepuis_refuse() {
        Trimestre t1 = trimestre("T1", TrimestreStatut.OUVERT);
        visa(CibleCloture.TRIMESTRE, "T1", NatureVisa.BUDGET);
        when(dossiers.pourTrimestre(t1)).thenReturn(new DossiersEnCours(1, 2, 0, 0, 0));

        BusinessException e = assertThrows(BusinessException.class, () -> controle.assertTrimestreCloturable(t1));

        assertEquals(String.format(ErrorMessages.CLOTURE_DOSSIERS_EN_COURS, "le trimestre T1",
                "1 ligne(s) budgétaire(s), 2 liquidation(s)"), e.getMessage());
    }

    @Test
    void trimestre_viseEtVide_cloturable() {
        Trimestre t1 = trimestre("T1", TrimestreStatut.OUVERT);
        visa(CibleCloture.TRIMESTRE, "T1", NatureVisa.BUDGET);
        when(dossiers.pourTrimestre(t1)).thenReturn(RIEN);

        assertDoesNotThrow(() -> controle.assertTrimestreCloturable(t1));
        assertTrue(controle.blocagesTrimestre(t1).isEmpty());
    }

    @Test
    void trimestre_refusTraceAuJournal() {
        Trimestre t1 = trimestre("T1", TrimestreStatut.OUVERT);
        when(dossiers.pourTrimestre(t1)).thenReturn(RIEN);

        assertThrows(BusinessException.class, () -> controle.assertTrimestreCloturable(t1));

        verify(refus).operationRefusee(ClotureControle.ACTION_CLOTURE_REFUSEE, "TRIMESTRE", "T1",
                String.format(ErrorMessages.CLOTURE_VISA_BUDGET_MANQUANT, "le trimestre T1"));
    }

    @Test
    void exercice_auteurDUnVisaNePeutPasCloturer() {
        ExerciceBudgetaire ex = exercice();
        when(dossiers.pourExercice(ex)).thenReturn(RIEN);
        when(trimestres.findAllByAnneeOrderByLibelleAsc(2027)).thenReturn(List.of());
        visa(CibleCloture.EXERCICE, "EX", NatureVisa.BUDGET);
        visa(CibleCloture.EXERCICE, "EX", NatureVisa.COMPTE);
        when(visas.findByCiblePublicIdIn(List.of("EX"))).thenReturn(List.of(VisaCloture.builder()
                .cibleType(CibleCloture.EXERCICE).ciblePublicId("EX").nature(NatureVisa.COMPTE)
                .auteurUsername("double_profil").auteurNom("Double Profil").build()));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("double_profil", null, List.of()));
        try {
            BusinessException e = assertThrows(BusinessException.class, () -> controle.assertExerciceCloturable(ex));
            assertEquals(String.format(ErrorMessages.CLOTURE_AUTEUR_VISA, "l'exercice 2027"), e.getMessage());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    // ── Exercice ──────────────────────────────────────────

    @Test
    void exercice_unSeulVisa_refuse() {
        ExerciceBudgetaire ex = exercice();
        when(dossiers.pourExercice(ex)).thenReturn(RIEN);
        when(trimestres.findAllByAnneeOrderByLibelleAsc(2027)).thenReturn(List.of());
        visa(CibleCloture.EXERCICE, "EX", NatureVisa.BUDGET);

        BusinessException e = assertThrows(BusinessException.class, () -> controle.assertExerciceCloturable(ex));

        assertEquals(String.format(ErrorMessages.CLOTURE_VISA_COMPTE_MANQUANT, "l'exercice 2027"), e.getMessage());
    }

    @Test
    void exercice_trimestreEncoreOuvert_refuse() {
        ExerciceBudgetaire ex = exercice();
        when(dossiers.pourExercice(ex)).thenReturn(RIEN);
        when(trimestres.findAllByAnneeOrderByLibelleAsc(2027)).thenReturn(List.of(
                trimestre("T1", TrimestreStatut.CLOTURE), trimestre("T2", TrimestreStatut.OUVERT)));
        visa(CibleCloture.EXERCICE, "EX", NatureVisa.BUDGET);
        visa(CibleCloture.EXERCICE, "EX", NatureVisa.COMPTE);

        BusinessException e = assertThrows(BusinessException.class, () -> controle.assertExerciceCloturable(ex));

        assertEquals(String.format(ErrorMessages.CLOTURE_TRIMESTRE_OUVERT, "T2"), e.getMessage());
    }

    @Test
    void exercice_tousLesBlocagesSontListes() {
        ExerciceBudgetaire ex = exercice();
        when(dossiers.pourExercice(ex)).thenReturn(new DossiersEnCours(0, 0, 1, 0, 3));
        when(trimestres.findAllByAnneeOrderByLibelleAsc(2027)).thenReturn(List.of(trimestre("T4", TrimestreStatut.OUVERT)));

        assertEquals(4, controle.blocagesExercice(ex).size());
    }

    @Test
    void exercice_deuxVisasRienEnCoursAucunTrimestreOuvert_cloturable() {
        ExerciceBudgetaire ex = exercice();
        when(dossiers.pourExercice(ex)).thenReturn(RIEN);
        when(trimestres.findAllByAnneeOrderByLibelleAsc(2027)).thenReturn(List.of(
                trimestre("T1", TrimestreStatut.CLOTURE), trimestre("T2", TrimestreStatut.INACTIF)));
        visa(CibleCloture.EXERCICE, "EX", NatureVisa.BUDGET);
        visa(CibleCloture.EXERCICE, "EX", NatureVisa.COMPTE);

        assertDoesNotThrow(() -> controle.assertExerciceCloturable(ex));
    }
}
