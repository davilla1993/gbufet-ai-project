package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.dto.ExerciceBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.enums.ExerciceStatus;
import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.mapper.ExerciceBudgetaireMapper;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.ExerciceBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.TrimestreRepository;
import com.dgtcp.gbufet_backend.cloture.service.ClotureControle;
import com.dgtcp.gbufet_backend.compte.service.ReportSoldeService;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Clôture explicite d'un exercice, séparée de la création du suivant. */
class ExerciceClotureTest {

    private final ExerciceBudgetaireRepository repository = mock(ExerciceBudgetaireRepository.class);
    private final ExerciceBudgetaireMapper mapper = mock(ExerciceBudgetaireMapper.class);
    private final TrimestreRepository trimestres = mock(TrimestreRepository.class);
    private final ReportSoldeService reportSolde = mock(ReportSoldeService.class);
    private final RowLocker rowLocker = mock(RowLocker.class);
    private final ClotureControle controle = mock(ClotureControle.class);
    private final ExerciceBudgetaireService service = new ExerciceBudgetaireService(repository, mapper,
            mock(AuditService.class), trimestres, reportSolde, rowLocker, controle);

    @BeforeEach
    void preparer() {
        when(rowLocker.lock(any())).thenAnswer(appel -> appel.getArgument(0));
        when(repository.save(any(ExerciceBudgetaire.class))).thenAnswer(appel -> appel.getArgument(0));
        when(mapper.toDto(any(ExerciceBudgetaire.class))).thenReturn(new ExerciceBudgetaireDTO());
    }

    private ExerciceBudgetaire exercice(int annee, ExerciceStatus statut) {
        ExerciceBudgetaire e = new ExerciceBudgetaire();
        e.setPublicId("EX" + annee);
        e.setAnnee(annee);
        e.setStatut(statut);
        when(repository.findByPublicId("EX" + annee)).thenReturn(Optional.of(e));
        return e;
    }

    private static Trimestre trimestre(String libelle, TrimestreStatut statut) {
        Trimestre t = new Trimestre();
        t.setLibelle(libelle);
        t.setStatut(statut);
        return t;
    }

    private static ExerciceBudgetaireDTO demande(int annee) {
        ExerciceBudgetaireDTO dto = new ExerciceBudgetaireDTO();
        dto.setAnnee(annee);
        dto.setLibelle("Exercice " + annee);
        return dto;
    }

    // ── Clôture ───────────────────────────────────────────

    @Test
    void cloturer_conditionsReunies_closLExerciceEtSesTrimestresJamaisOuverts() {
        ExerciceBudgetaire ex = exercice(2027, ExerciceStatus.OUVERT);
        Trimestre t4 = trimestre("T4", TrimestreStatut.INACTIF);
        when(trimestres.findAllByAnneeOrderByLibelleAsc(2027)).thenReturn(List.of(trimestre("T1", TrimestreStatut.CLOTURE), t4));

        service.cloturerExercice("EX2027");

        assertEquals(ExerciceStatus.CLOS, ex.getStatut());
        assertNotNull(ex.getDateCloture());
        assertEquals(TrimestreStatut.CLOTURE, t4.getStatut());
        // Le solde n'est reporté qu'à la création de l'exercice suivant
        verify(reportSolde, never()).reporter(any(), any());
    }

    @Test
    void cloturer_conditionsNonReunies_rienNeChange() {
        ExerciceBudgetaire ex = exercice(2027, ExerciceStatus.OUVERT);
        doThrow(new BusinessException("visa manquant")).when(controle).assertExerciceCloturable(ex);

        assertThrows(BusinessException.class, () -> service.cloturerExercice("EX2027"));

        assertEquals(ExerciceStatus.OUVERT, ex.getStatut());
        assertNull(ex.getDateCloture());
        verify(repository, never()).save(any());
    }

    @Test
    void cloturer_dejaClos_refuse() {
        exercice(2026, ExerciceStatus.CLOS);

        BusinessException e = assertThrows(BusinessException.class, () -> service.cloturerExercice("EX2026"));

        assertEquals(String.format(ErrorMessages.EXERCICE_DEJA_CLOS, 2026), e.getMessage());
    }

    // ── Création du suivant ───────────────────────────────

    @Test
    void creer_alorsQuUnExerciceEstOuvert_refuse() {
        when(repository.findByAnnee(2028)).thenReturn(Optional.empty());
        ExerciceBudgetaire ouvert = exercice(2027, ExerciceStatus.OUVERT);
        when(repository.findByStatut(ExerciceStatus.OUVERT)).thenReturn(Optional.of(ouvert));

        BusinessException e = assertThrows(BusinessException.class, () -> service.create(demande(2028)));

        assertEquals(String.format(ErrorMessages.EXERCICE_ENCORE_OUVERT, 2027), e.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void creer_anneeNonPosterieureAuDernierExercice_refuse() {
        when(repository.findByAnnee(2026)).thenReturn(Optional.empty());
        when(repository.findByStatut(ExerciceStatus.OUVERT)).thenReturn(Optional.empty());
        ExerciceBudgetaire clos = exercice(2027, ExerciceStatus.CLOS);
        when(repository.findTopByOrderByAnneeDesc()).thenReturn(Optional.of(clos));

        BusinessException e = assertThrows(BusinessException.class, () -> service.create(demande(2026)));

        assertEquals(String.format(ErrorMessages.EXERCICE_ANNEE_NON_POSTERIEURE, 2026, 2027), e.getMessage());
    }

    @Test
    void creer_apresCloture_reporteLeSoldeDuDernierExercice() {
        ExerciceBudgetaire clos = exercice(2027, ExerciceStatus.CLOS);
        ExerciceBudgetaire nouveau = new ExerciceBudgetaire();
        nouveau.setAnnee(2028);
        when(repository.findByAnnee(2028)).thenReturn(Optional.empty());
        when(repository.findByStatut(ExerciceStatus.OUVERT)).thenReturn(Optional.empty());
        when(repository.findTopByOrderByAnneeDesc()).thenReturn(Optional.of(clos));
        when(mapper.toEntity(any(ExerciceBudgetaireDTO.class))).thenReturn(nouveau);

        service.create(demande(2028));

        assertEquals(ExerciceStatus.OUVERT, nouveau.getStatut());
        verify(reportSolde).reporter(clos, nouveau);
    }
}
