package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.dto.TrimestreDTO;
import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.mapper.TrimestreMapper;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.BudgetStatusRepository;
import com.dgtcp.gbufet_backend.budget.repository.ExerciceBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.TrimestreRepository;
import com.dgtcp.gbufet_backend.cloture.service.ClotureControle;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Ordre d'ouverture des trimestres : un trimestre ne s'ouvre que si tous ses précédents sont clôturés. */
class TrimestreServiceOuvertureTest {

    private static final int ANNEE = 2027;

    private final TrimestreRepository repository = mock(TrimestreRepository.class);
    private final RowLocker rowLocker = mock(RowLocker.class);
    private final ExerciceBudgetaireRepository exerciceRepository = mock(ExerciceBudgetaireRepository.class);
    private final TrimestreMapper mapper = mock(TrimestreMapper.class);

    private final TrimestreService service = new TrimestreService(repository, mock(LigneBudgetaireRepository.class),
            mock(BudgetStatusRepository.class), mapper, mock(AuditService.class), rowLocker,
            exerciceRepository, mock(ExerciceControle.class), mock(ClotureControle.class));

    @BeforeEach
    void preparer() {
        when(rowLocker.lock(any())).thenAnswer(appel -> appel.getArgument(0));
        when(exerciceRepository.findByAnnee(ANNEE)).thenReturn(Optional.of(new ExerciceBudgetaire()));
        when(repository.save(any(Trimestre.class))).thenAnswer(appel -> appel.getArgument(0));
        when(mapper.toDto(any(Trimestre.class))).thenReturn(new TrimestreDTO());
    }

    private Trimestre trimestre(String libelle, TrimestreStatut statut) {
        Trimestre t = new Trimestre();
        t.setPublicId(libelle);
        t.setLibelle(libelle);
        t.setAnnee(ANNEE);
        t.setStatut(statut);
        when(repository.findByPublicId(libelle)).thenReturn(Optional.of(t));
        return t;
    }

    private void annee(Trimestre... trimestres) {
        when(repository.findAllByAnneeOrderByLibelleAsc(ANNEE)).thenReturn(List.of(trimestres));
    }

    @Test
    void premierTrimestreOuvrable() {
        Trimestre t1 = trimestre("T1", TrimestreStatut.INACTIF);
        annee(t1, trimestre("T2", TrimestreStatut.INACTIF));

        service.ouvrir("T1");

        assertEquals(TrimestreStatut.OUVERT, t1.getStatut());
    }

    @Test
    void trimestreRefuseTantQueLePrecedentNEstPasCloture() {
        Trimestre t1 = trimestre("T1", TrimestreStatut.INACTIF);
        Trimestre t2 = trimestre("T2", TrimestreStatut.INACTIF);
        Trimestre t3 = trimestre("T3", TrimestreStatut.INACTIF);
        annee(t1, t2, t3);

        BusinessException e = assertThrows(BusinessException.class, () -> service.ouvrir("T3"));

        assertEquals(String.format(ErrorMessages.TRIMESTRE_OUVERTURE_PRECEDENT_NON_CLOS, "T1"), e.getMessage());
        assertEquals(TrimestreStatut.INACTIF, t3.getStatut());
        verify(repository, never()).save(any(Trimestre.class));
    }

    @Test
    void trimestreOuvrableQuandLesPrecedentsSontClotures() {
        Trimestre t3 = trimestre("T3", TrimestreStatut.INACTIF);
        annee(trimestre("T1", TrimestreStatut.CLOTURE), trimestre("T2", TrimestreStatut.CLOTURE), t3);

        service.ouvrir("T3");

        assertEquals(TrimestreStatut.OUVERT, t3.getStatut());
    }
}
