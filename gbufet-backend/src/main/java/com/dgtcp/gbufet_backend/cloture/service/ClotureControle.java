package com.dgtcp.gbufet_backend.cloture.service;

import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.TrimestreRepository;
import com.dgtcp.gbufet_backend.cloture.dto.DossiersEnCours;
import com.dgtcp.gbufet_backend.cloture.enums.CibleCloture;
import com.dgtcp.gbufet_backend.cloture.enums.NatureVisa;
import com.dgtcp.gbufet_backend.cloture.repository.VisaClotureRepository;
import com.dgtcp.gbufet_backend.audit.service.RefusAuditRecorder;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Conditions d'une clôture : visas requis posés et plus aucun dossier en cours. Appelé par la clôture
 * elle-même (qui recontrôle tout, un visa n'étant qu'une attestation) et par l'écran « Clôtures ».
 */
@Component
@RequiredArgsConstructor
public class ClotureControle {

    private final VisaClotureRepository visaRepository;
    private final DossiersEnCoursService dossiersService;
    private final TrimestreRepository trimestreRepository;
    private final RefusAuditRecorder refusRecorder;

    /** Action du journal d'audit pour une clôture refusée. */
    public static final String ACTION_CLOTURE_REFUSEE = "CLOTURE_DENIED";

    /** Raisons qui s'opposent à la clôture du trimestre ; vide si elle est possible. */
    public List<String> blocagesTrimestre(Trimestre trimestre) {
        return blocagesTrimestre(trimestre, dossiersService.pourTrimestre(trimestre),
                visaPose(CibleCloture.TRIMESTRE, trimestre.getPublicId(), NatureVisa.BUDGET));
    }

    /** Même règle, à partir de dossiers déjà comptés et d'un visa déjà lu (écran « Clôtures »). */
    public List<String> blocagesTrimestre(Trimestre trimestre, DossiersEnCours dossiers, boolean visaBudget) {
        List<String> blocages = new ArrayList<>();
        String cible = "le trimestre " + trimestre.getLibelle();
        if (!dossiers.aucun()) {
            blocages.add(String.format(ErrorMessages.CLOTURE_DOSSIERS_EN_COURS, cible, dossiers.decrire()));
        }
        if (!visaBudget) {
            blocages.add(String.format(ErrorMessages.CLOTURE_VISA_BUDGET_MANQUANT, cible));
        }
        return blocages;
    }

    /** Raisons qui s'opposent à la clôture de l'exercice ; vide si elle est possible. */
    public List<String> blocagesExercice(ExerciceBudgetaire exercice) {
        return blocagesExercice(exercice,
                trimestreRepository.findAllByAnneeOrderByLibelleAsc(exercice.getAnnee()),
                dossiersService.pourExercice(exercice),
                visaPose(CibleCloture.EXERCICE, exercice.getPublicId(), NatureVisa.BUDGET),
                visaPose(CibleCloture.EXERCICE, exercice.getPublicId(), NatureVisa.COMPTE));
    }

    /** Même règle, à partir de trimestres, de dossiers et de visas déjà lus (écran « Clôtures »). */
    public List<String> blocagesExercice(ExerciceBudgetaire exercice, List<Trimestre> trimestres,
                                         DossiersEnCours dossiers, boolean visaBudget, boolean visaCompte) {
        List<String> blocages = new ArrayList<>();
        String cible = "l'exercice " + exercice.getAnnee();
        trimestres.stream()
                .filter(t -> t.getStatut() == TrimestreStatut.OUVERT)
                .forEach(t -> blocages.add(String.format(ErrorMessages.CLOTURE_TRIMESTRE_OUVERT, t.getLibelle())));
        if (!dossiers.aucun()) {
            blocages.add(String.format(ErrorMessages.CLOTURE_DOSSIERS_EN_COURS, cible, dossiers.decrire()));
        }
        if (!visaBudget) {
            blocages.add(String.format(ErrorMessages.CLOTURE_VISA_BUDGET_MANQUANT, cible));
        }
        if (!visaCompte) {
            blocages.add(String.format(ErrorMessages.CLOTURE_VISA_COMPTE_MANQUANT, cible));
        }
        return blocages;
    }

    /** Refuse la clôture du trimestre avec la première raison qui s'y oppose. */
    public void assertTrimestreCloturable(Trimestre trimestre) {
        List<String> blocages = blocagesTrimestre(trimestre);
        refuserAuteurDUnVisa(blocages, trimestre.getPublicId(), "le trimestre " + trimestre.getLibelle());
        refuser(blocages, CibleCloture.TRIMESTRE, trimestre.getPublicId());
    }

    /** Refuse la clôture de l'exercice avec la première raison qui s'y oppose. */
    public void assertExerciceCloturable(ExerciceBudgetaire exercice) {
        List<String> blocages = blocagesExercice(exercice);
        refuserAuteurDUnVisa(blocages, exercice.getPublicId(), "l'exercice " + exercice.getAnnee());
        refuser(blocages, CibleCloture.EXERCICE, exercice.getPublicId());
    }

    /**
     * Celui qui vise ne clôture pas : le non-cumul des permissions est contrôlé à l'attribution des rôles,
     * ce contrôle-ci le garantit au moment de l'action (compte à deux profils, base modifiée hors application).
     */
    private void refuserAuteurDUnVisa(List<String> blocages, String ciblePublicId, String cible) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return;
        boolean auteur = visaRepository.findByCiblePublicIdIn(List.of(ciblePublicId)).stream()
                .anyMatch(v -> v.getAuteurUsername().equals(auth.getName()));
        if (auteur) {
            blocages.add(String.format(ErrorMessages.CLOTURE_AUTEUR_VISA, cible));
        }
    }

    /** Refus tracé au journal d'audit (transaction distincte : il survit à l'annulation de la clôture). */
    private void refuser(List<String> blocages, CibleCloture cible, String ciblePublicId) {
        if (!blocages.isEmpty()) {
            refusRecorder.operationRefusee(ACTION_CLOTURE_REFUSEE, cible.name(), ciblePublicId, blocages.get(0));
            throw new BusinessException(blocages.get(0));
        }
    }

    private boolean visaPose(CibleCloture cible, String publicId, NatureVisa nature) {
        return visaRepository.existsByCibleTypeAndCiblePublicIdAndNature(cible, publicId, nature);
    }
}
