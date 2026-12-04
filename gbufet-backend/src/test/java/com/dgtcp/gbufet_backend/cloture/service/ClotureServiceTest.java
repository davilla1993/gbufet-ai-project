package com.dgtcp.gbufet_backend.cloture.service;

import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.audit.service.RefusAuditRecorder;
import com.dgtcp.gbufet_backend.budget.enums.ExerciceStatus;
import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.ExerciceBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.TrimestreRepository;
import com.dgtcp.gbufet_backend.cloture.dto.DossiersEnCours;
import com.dgtcp.gbufet_backend.cloture.enums.CibleCloture;
import com.dgtcp.gbufet_backend.cloture.enums.NatureVisa;
import com.dgtcp.gbufet_backend.cloture.model.VisaCloture;
import com.dgtcp.gbufet_backend.cloture.repository.VisaClotureRepository;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Poser et retirer un visa de clôture. */
class ClotureServiceTest {

    private static final DossiersEnCours RIEN = new DossiersEnCours(0, 0, 0, 0, 0);

    private final VisaClotureRepository visas = mock(VisaClotureRepository.class);
    private final TrimestreRepository trimestres = mock(TrimestreRepository.class);
    private final ExerciceBudgetaireRepository exercices = mock(ExerciceBudgetaireRepository.class);
    private final DossiersEnCoursService dossiers = mock(DossiersEnCoursService.class);
    private final RowLocker rowLocker = mock(RowLocker.class);
    private final RefusAuditRecorder refus = mock(RefusAuditRecorder.class);
    private final ClotureService service = new ClotureService(visas, trimestres, exercices, dossiers,
            mock(ClotureControle.class), mock(UserRepository.class), mock(AuditService.class), rowLocker, refus);

    @BeforeEach
    void preparer() {
        when(rowLocker.lock(any())).thenAnswer(appel -> appel.getArgument(0));
        connecter("nam");
    }

    @AfterEach
    void nettoyer() {
        SecurityContextHolder.clearContext();
    }

    private static void connecter(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, null, List.of()));
    }

    private Trimestre trimestre(TrimestreStatut statut) {
        Trimestre t = new Trimestre();
        t.setPublicId("T1");
        t.setLibelle("T1");
        t.setAnnee(2027);
        t.setStatut(statut);
        when(trimestres.findByPublicId("T1")).thenReturn(Optional.of(t));
        return t;
    }

    private ExerciceBudgetaire exercice(ExerciceStatus statut) {
        ExerciceBudgetaire e = new ExerciceBudgetaire();
        e.setPublicId("EX");
        e.setAnnee(2027);
        e.setStatut(statut);
        when(exercices.findByPublicId("EX")).thenReturn(Optional.of(e));
        return e;
    }

    private VisaCloture visaExistant(CibleCloture cible, String id, NatureVisa nature, String auteur) {
        VisaCloture v = VisaCloture.builder().cibleType(cible).ciblePublicId(id).nature(nature)
                .auteurUsername(auteur).auteurNom(auteur).build();
        when(visas.findByCibleTypeAndCiblePublicIdAndNature(cible, id, nature)).thenReturn(Optional.of(v));
        when(visas.existsByCibleTypeAndCiblePublicIdAndNature(cible, id, nature)).thenReturn(true);
        return v;
    }

    // ── Trimestre ─────────────────────────────────────────

    @Test
    void viserTrimestre_rienEnCours_poseLeVisaAuNomDeLAuteur() {
        when(dossiers.pourTrimestre(trimestre(TrimestreStatut.OUVERT))).thenReturn(RIEN);

        service.viserTrimestre("T1");

        ArgumentCaptor<VisaCloture> visa = ArgumentCaptor.forClass(VisaCloture.class);
        verify(visas).save(visa.capture());
        assertEquals(CibleCloture.TRIMESTRE, visa.getValue().getCibleType());
        assertEquals(NatureVisa.BUDGET, visa.getValue().getNature());
        assertEquals("nam", visa.getValue().getAuteurUsername());
    }

    @Test
    void viserTrimestre_dossierEnCours_refuse() {
        when(dossiers.pourTrimestre(trimestre(TrimestreStatut.OUVERT))).thenReturn(new DossiersEnCours(0, 0, 0, 2, 0));

        BusinessException e = assertThrows(BusinessException.class, () -> service.viserTrimestre("T1"));

        assertEquals(String.format(ErrorMessages.VISA_DOSSIERS_EN_COURS, "le trimestre T1", "2 aménagement(s)"), e.getMessage());
        verify(visas, never()).save(any());
    }

    @Test
    void viserTrimestre_nonOuvert_refuse() {
        trimestre(TrimestreStatut.INACTIF);

        BusinessException e = assertThrows(BusinessException.class, () -> service.viserTrimestre("T1"));

        assertEquals(ErrorMessages.VISA_TRIMESTRE_NON_OUVERT, e.getMessage());
    }

    @Test
    void viserTrimestre_dejaVise_refuse() {
        when(dossiers.pourTrimestre(trimestre(TrimestreStatut.OUVERT))).thenReturn(RIEN);
        visaExistant(CibleCloture.TRIMESTRE, "T1", NatureVisa.BUDGET, "nam");

        BusinessException e = assertThrows(BusinessException.class, () -> service.viserTrimestre("T1"));

        assertEquals(ErrorMessages.VISA_DEJA_POSE, e.getMessage());
    }

    @Test
    void retirerVisa_parSonAuteur_supprimeLeVisa() {
        trimestre(TrimestreStatut.OUVERT);
        VisaCloture v = visaExistant(CibleCloture.TRIMESTRE, "T1", NatureVisa.BUDGET, "nam");

        service.retirerVisaTrimestre("T1");

        verify(visas).delete(v);
    }

    @Test
    void retirerVisa_parUnAutre_refuse() {
        trimestre(TrimestreStatut.OUVERT);
        visaExistant(CibleCloture.TRIMESTRE, "T1", NatureVisa.BUDGET, "autre_cdfm");

        BusinessException e = assertThrows(BusinessException.class, () -> service.retirerVisaTrimestre("T1"));

        assertEquals(ErrorMessages.VISA_RETRAIT_AUTEUR, e.getMessage());
        verify(visas, never()).delete(any());
        verify(refus).operationRefusee(ClotureService.ACTION_VISA_REFUSE, "TRIMESTRE", "T1", ErrorMessages.VISA_RETRAIT_AUTEUR);
    }

    @Test
    void retirerVisa_trimestreCloture_refuse() {
        trimestre(TrimestreStatut.CLOTURE);

        assertThrows(BusinessException.class, () -> service.retirerVisaTrimestre("T1"));
    }

    // ── État (écran « Clôtures ») ─────────────────────────

    @Test
    void etat_neCompteLesDossiersQueDuTrimestreOuvert_etMarqueLeVisaRetirableParSonAuteur() {
        ExerciceBudgetaire ex = exercice(ExerciceStatus.OUVERT);
        Trimestre t1 = new Trimestre(); t1.setPublicId("T1"); t1.setLibelle("T1"); t1.setAnnee(2027); t1.setStatut(TrimestreStatut.CLOTURE);
        Trimestre t2 = new Trimestre(); t2.setPublicId("T2"); t2.setLibelle("T2"); t2.setAnnee(2027); t2.setStatut(TrimestreStatut.OUVERT);
        when(trimestres.findAllByAnneeOrderByLibelleAsc(2027)).thenReturn(List.of(t1, t2));
        when(dossiers.pourExercice(ex)).thenReturn(RIEN);
        when(dossiers.pourTrimestre(t2)).thenReturn(new DossiersEnCours(0, 1, 0, 0, 0));
        VisaCloture visaT2 = VisaCloture.builder().cibleType(CibleCloture.TRIMESTRE).ciblePublicId("T2")
                .nature(NatureVisa.BUDGET).auteurUsername("nam").auteurNom("Nam").build();
        when(visas.findByCiblePublicIdIn(List.of("T1", "T2", "EX"))).thenReturn(List.of(visaT2));

        var etat = service.etat("EX");

        assertEquals(new DossiersEnCours(0, 1, 0, 0, 0), etat.trimestres().get(1).dossiers());
        assertEquals(true, etat.trimestres().get(1).visa().retirable());
        assertEquals(null, etat.trimestres().get(0).visa());
        assertEquals(null, etat.visaBudget());
        verify(dossiers, never()).pourTrimestre(t1);
    }

    // ── Exercice ──────────────────────────────────────────

    @Test
    void viserExercice_budget_ignoreLesOperationsDuCompte() {
        when(dossiers.pourExercice(exercice(ExerciceStatus.OUVERT))).thenReturn(new DossiersEnCours(0, 0, 0, 0, 5));

        service.viserExercice("EX", NatureVisa.BUDGET);

        verify(visas).save(any(VisaCloture.class));
    }

    @Test
    void viserExercice_budget_refuseSiUneLiquidationEstEnCours() {
        when(dossiers.pourExercice(exercice(ExerciceStatus.OUVERT))).thenReturn(new DossiersEnCours(0, 1, 0, 0, 0));

        assertThrows(BusinessException.class, () -> service.viserExercice("EX", NatureVisa.BUDGET));
    }

    @Test
    void viserExercice_compte_ignoreLesDossiersDuBudget() {
        connecter("tge");
        when(dossiers.pourExercice(exercice(ExerciceStatus.OUVERT))).thenReturn(new DossiersEnCours(4, 3, 0, 2, 0));

        service.viserExercice("EX", NatureVisa.COMPTE);

        verify(visas).save(any(VisaCloture.class));
    }

    @Test
    void viserExercice_compte_refuseSiOperationOuDepassementEnAttente() {
        connecter("tge");
        when(dossiers.pourExercice(exercice(ExerciceStatus.OUVERT))).thenReturn(new DossiersEnCours(0, 0, 1, 0, 2));

        BusinessException e = assertThrows(BusinessException.class, () -> service.viserExercice("EX", NatureVisa.COMPTE));

        assertEquals(String.format(ErrorMessages.VISA_DOSSIERS_EN_COURS, "l'exercice 2027",
                "1 dépassement(s) en attente du TGE, 2 opération(s) du compte"), e.getMessage());
    }

    @Test
    void viserExercice_clos_refuse() {
        exercice(ExerciceStatus.CLOS);

        BusinessException e = assertThrows(BusinessException.class, () -> service.viserExercice("EX", NatureVisa.BUDGET));

        assertEquals(ErrorMessages.VISA_EXERCICE_NON_OUVERT, e.getMessage());
    }
}
