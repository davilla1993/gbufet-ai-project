package com.dgtcp.gbufet_backend.cloture.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.audit.service.RefusAuditRecorder;
import com.dgtcp.gbufet_backend.budget.enums.ExerciceStatus;
import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.ExerciceBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.TrimestreRepository;
import com.dgtcp.gbufet_backend.cloture.dto.DossiersEnCours;
import com.dgtcp.gbufet_backend.cloture.dto.EtatClotureDTO;
import com.dgtcp.gbufet_backend.cloture.dto.EtatTrimestreDTO;
import com.dgtcp.gbufet_backend.cloture.dto.VisaClotureDTO;
import com.dgtcp.gbufet_backend.cloture.enums.CibleCloture;
import com.dgtcp.gbufet_backend.cloture.enums.NatureVisa;
import com.dgtcp.gbufet_backend.cloture.model.VisaCloture;
import com.dgtcp.gbufet_backend.cloture.repository.VisaClotureRepository;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Visas de clôture (poser, retirer) et état des clôtures d'un exercice. La clôture elle-même reste dans
 * {@code TrimestreService} et {@code ExerciceBudgetaireService}, qui appellent {@link ClotureControle}.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ClotureService {

    private final VisaClotureRepository visaRepository;
    private final TrimestreRepository trimestreRepository;
    private final ExerciceBudgetaireRepository exerciceRepository;
    private final DossiersEnCoursService dossiersService;
    private final ClotureControle controle;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final RowLocker rowLocker;
    private final RefusAuditRecorder refusRecorder;

    /** Action du journal d'audit pour un visa ou un retrait de visa refusé. */
    public static final String ACTION_VISA_REFUSE = "VISA_CLOTURE_DENIED";

    private static final DossiersEnCours AUCUN_DOSSIER = new DossiersEnCours(0, 0, 0, 0, 0);

    // ── État ──────────────────────────────────────────────────────────────────

    /**
     * État de l'exercice et de ses trimestres. Chaque donnée n'est lue qu'une fois : les visas de l'exercice
     * et de ses trimestres en une requête, les dossiers comptés pour l'exercice et le seul trimestre ouvert
     * (un trimestre jamais ouvert ou clôturé n'a rien à viser).
     */
    @Transactional(readOnly = true)
    public EtatClotureDTO etat(String exercicePublicId) {
        ExerciceBudgetaire exercice = exercice(exercicePublicId);
        boolean ouvert = exercice.getStatut() == ExerciceStatus.OUVERT;
        List<Trimestre> trimestres = trimestreRepository.findAllByAnneeOrderByLibelleAsc(exercice.getAnnee());

        List<String> cibles = new ArrayList<>(trimestres.stream().map(Trimestre::getPublicId).toList());
        cibles.add(exercice.getPublicId());
        List<VisaCloture> visas = visaRepository.findByCiblePublicIdIn(cibles);

        VisaCloture visaBudget = visa(visas, exercice.getPublicId(), NatureVisa.BUDGET);
        VisaCloture visaCompte = visa(visas, exercice.getPublicId(), NatureVisa.COMPTE);
        DossiersEnCours dossiers = ouvert ? dossiersService.pourExercice(exercice) : AUCUN_DOSSIER;

        return new EtatClotureDTO(exercice.getPublicId(), exercice.getAnnee(), exercice.getLibelle(), exercice.getStatut(),
                dossiers, dto(visaBudget, ouvert), dto(visaCompte, ouvert),
                ouvert ? controle.blocagesExercice(exercice, trimestres, dossiers, visaBudget != null, visaCompte != null) : List.of(),
                trimestres.stream().map(t -> etatTrimestre(t, visa(visas, t.getPublicId(), NatureVisa.BUDGET))).toList());
    }

    private EtatTrimestreDTO etatTrimestre(Trimestre t, VisaCloture visa) {
        boolean ouvert = t.getStatut() == TrimestreStatut.OUVERT;
        DossiersEnCours dossiers = ouvert ? dossiersService.pourTrimestre(t) : AUCUN_DOSSIER;
        return new EtatTrimestreDTO(t.getPublicId(), t.getLibelle(), t.getStatut(), dossiers, dto(visa, ouvert),
                ouvert ? controle.blocagesTrimestre(t, dossiers, visa != null) : List.of());
    }

    private static VisaCloture visa(List<VisaCloture> visas, String ciblePublicId, NatureVisa nature) {
        return visas.stream()
                .filter(v -> v.getCiblePublicId().equals(ciblePublicId) && v.getNature() == nature)
                .findFirst().orElse(null);
    }

    /** {@code retirable} : l'utilisateur connecté est l'auteur du visa et la cible est encore ouverte. */
    private static VisaClotureDTO dto(VisaCloture v, boolean cibleOuverte) {
        return v == null ? null : new VisaClotureDTO(v.getNature(), v.getAuteurNom(), v.getCreatedAt(),
                cibleOuverte && v.getAuteurUsername().equals(username()));
    }

    // ── Visa d'un trimestre (CDFM) ────────────────────────────────────────────

    public void viserTrimestre(String trimestrePublicId) {
        Trimestre trimestre = rowLocker.lock(trimestre(trimestrePublicId));
        if (trimestre.getStatut() != TrimestreStatut.OUVERT) {
            throw new BusinessException(ErrorMessages.VISA_TRIMESTRE_NON_OUVERT);
        }
        String cible = "le trimestre " + trimestre.getLibelle();
        DossiersEnCours dossiers = dossiersService.pourTrimestre(trimestre);
        if (!dossiers.aucun()) {
            throw refus(CibleCloture.TRIMESTRE, trimestre.getPublicId(),
                    String.format(ErrorMessages.VISA_DOSSIERS_EN_COURS, cible, dossiers.decrire()));
        }
        poser(CibleCloture.TRIMESTRE, trimestre.getPublicId(), NatureVisa.BUDGET,
                "Visa de clôture du trimestre " + trimestre.getLibelle() + " " + trimestre.getAnnee());
    }

    public void retirerVisaTrimestre(String trimestrePublicId) {
        Trimestre trimestre = rowLocker.lock(trimestre(trimestrePublicId));
        if (trimestre.getStatut() != TrimestreStatut.OUVERT) {
            throw new BusinessException(ErrorMessages.VISA_TRIMESTRE_NON_OUVERT);
        }
        retirer(CibleCloture.TRIMESTRE, trimestre.getPublicId(), NatureVisa.BUDGET,
                "Retrait du visa de clôture du trimestre " + trimestre.getLibelle() + " " + trimestre.getAnnee());
    }

    // ── Visas d'un exercice (CDFM : budget ; TGE : compte) ────────────────────

    public void viserExercice(String exercicePublicId, NatureVisa nature) {
        ExerciceBudgetaire exercice = rowLocker.lock(exercice(exercicePublicId));
        if (exercice.getStatut() != ExerciceStatus.OUVERT) {
            throw new BusinessException(ErrorMessages.VISA_EXERCICE_NON_OUVERT);
        }
        // Chacun atteste son périmètre : le CDFM les dossiers du budget, le TGE ceux du compte
        DossiersEnCours dossiers = dossiersService.pourExercice(exercice);
        DossiersEnCours perimetre = nature == NatureVisa.BUDGET
                ? new DossiersEnCours(dossiers.lignes(), dossiers.liquidations(), dossiers.depassements(), dossiers.amenagements(), 0)
                : new DossiersEnCours(0, 0, dossiers.depassements(), 0, dossiers.operations());
        if (!perimetre.aucun()) {
            throw refus(CibleCloture.EXERCICE, exercice.getPublicId(), String.format(ErrorMessages.VISA_DOSSIERS_EN_COURS,
                    "l'exercice " + exercice.getAnnee(), perimetre.decrire()));
        }
        poser(CibleCloture.EXERCICE, exercice.getPublicId(), nature,
                "Visa de clôture de l'exercice " + exercice.getAnnee() + " (" + libelle(nature) + ")");
    }

    public void retirerVisaExercice(String exercicePublicId, NatureVisa nature) {
        ExerciceBudgetaire exercice = rowLocker.lock(exercice(exercicePublicId));
        if (exercice.getStatut() != ExerciceStatus.OUVERT) {
            throw new BusinessException(ErrorMessages.VISA_EXERCICE_NON_OUVERT);
        }
        retirer(CibleCloture.EXERCICE, exercice.getPublicId(), nature,
                "Retrait du visa de clôture de l'exercice " + exercice.getAnnee() + " (" + libelle(nature) + ")");
    }

    // ── Interne ───────────────────────────────────────────────────────────────

    private void poser(CibleCloture cible, String publicId, NatureVisa nature, String details) {
        if (visaRepository.existsByCibleTypeAndCiblePublicIdAndNature(cible, publicId, nature)) {
            throw new BusinessException(ErrorMessages.VISA_DEJA_POSE);
        }
        String username = username();
        String nom = userRepository.findByUsername(username)
                .map(u -> u.getFirstName() + " " + u.getLastName())
                .orElse(username);
        visaRepository.save(VisaCloture.builder()
                .cibleType(cible).ciblePublicId(publicId).nature(nature)
                .auteurUsername(username).auteurNom(nom)
                .build());
        auditService.logAction("VISA_CLOTURE", cible.name(), publicId, details, AuditLog.ActionStatus.SUCCESS);
    }

    private void retirer(CibleCloture cible, String publicId, NatureVisa nature, String details) {
        VisaCloture visa = visaRepository.findByCibleTypeAndCiblePublicIdAndNature(cible, publicId, nature)
                .orElseThrow(() -> new BusinessException(ErrorMessages.VISA_INTROUVABLE));
        if (!visa.getAuteurUsername().equals(username())) {
            throw refus(cible, publicId, ErrorMessages.VISA_RETRAIT_AUTEUR);
        }
        visaRepository.delete(visa);
        auditService.logAction("RETRAIT_VISA_CLOTURE", cible.name(), publicId, details, AuditLog.ActionStatus.SUCCESS);
    }

    /** Refus tracé au journal d'audit (transaction distincte : il survit à l'annulation de celle-ci). */
    private BusinessException refus(CibleCloture cible, String publicId, String motif) {
        refusRecorder.operationRefusee(ACTION_VISA_REFUSE, cible.name(), publicId, motif);
        return new BusinessException(motif);
    }

    private static String libelle(NatureVisa nature) {
        return nature == NatureVisa.BUDGET ? "budget" : "compte Fonds d'Équipement";
    }

    private static String username() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private Trimestre trimestre(String publicId) {
        return trimestreRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.TRIMESTRE_NOT_FOUND));
    }

    private ExerciceBudgetaire exercice(String publicId) {
        return exerciceRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.EXERCICE_NOT_FOUND));
    }
}
