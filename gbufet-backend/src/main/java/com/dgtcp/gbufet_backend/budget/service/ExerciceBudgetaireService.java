package com.dgtcp.gbufet_backend.budget.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.dto.ExerciceBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.enums.ExerciceStatus;
import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.mapper.ExerciceBudgetaireMapper;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.repository.ExerciceBudgetaireRepository;
import com.dgtcp.gbufet_backend.cloture.service.ClotureControle;
import com.dgtcp.gbufet_backend.compte.service.ReportSoldeService;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.TrimestreRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Service
@RequiredArgsConstructor
@Transactional
public class ExerciceBudgetaireService {

    private final ExerciceBudgetaireRepository repository;
    private final ExerciceBudgetaireMapper mapper;
    private final AuditService auditService;
    private final TrimestreRepository trimestreRepository;
    private final ReportSoldeService reportSoldeService;
    private final RowLocker rowLocker;
    private final ClotureControle clotureControle;

    @Transactional(readOnly = true)
    public Page<ExerciceBudgetaireDTO> getAll(Pageable pageable) {
        // Sans tri demandé : le plus récent d'abord
        Pageable page = pageable.getSort().isSorted() ? pageable
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "annee"));
        return repository.findAll(page).map(mapper::toDto);
    }

    public ExerciceBudgetaireDTO create(ExerciceBudgetaireDTO dto) {
        // Verrou sur le dernier exercice avant tout contrôle : deux créations simultanées passent l'une après
        // l'autre, la seconde voit l'exercice ouvert par la première. (Tout premier exercice : index unique en base.)
        ExerciceBudgetaire ancien = repository.findTopByOrderByAnneeDesc().map(rowLocker::lock).orElse(null);

        if (repository.findByAnnee(dto.getAnnee()).isPresent()) {
            throw new BusinessException(String.format(ErrorMessages.EXERCICE_ANNEE_ALREADY_EXISTS, dto.getAnnee()));
        }

        // Un seul exercice ouvert : le précédent se clôture par une action distincte, après ses visas
        repository.findByStatut(ExerciceStatus.OUVERT).ifPresent(ouvert -> {
            throw new BusinessException(String.format(ErrorMessages.EXERCICE_ENCORE_OUVERT, ouvert.getAnnee()));
        });
        // Dernier exercice (clos) : le nouvel exercice lui succède et reprend le solde de son compte
        if (ancien != null && dto.getAnnee() <= ancien.getAnnee()) {
            throw new BusinessException(String.format(ErrorMessages.EXERCICE_ANNEE_NON_POSTERIEURE,
                    dto.getAnnee(), ancien.getAnnee()));
        }

        ExerciceBudgetaire entity = mapper.toEntity(dto);
        entity.setStatut(ExerciceStatus.OUVERT);
        if (entity.getDateOuverture() == null) {
            entity.setDateOuverture(LocalDate.now());
        }

        ExerciceBudgetaire saved = repository.save(entity);
        
        // Création automatique des trimestres
        createDefaultTrimestres(saved.getAnnee());

        // Le solde du compte de réserve est annuel : celui du dernier exercice est reporté sur le nouveau
        if (ancien != null) {
            reportSoldeService.reporter(ancien, saved);
        }

        auditService.logAction("CREATE", "EXERCICE_BUDGETAIRE", saved.getPublicId(),
                "Création et ouverture de l'exercice: " + saved.getAnnee(), AuditLog.ActionStatus.SUCCESS);
        return mapper.toDto(saved);
    }

    /**
     * Clôture définitive d'un exercice, prononcée par l'OD : seul point de clôture. Exige les visas du
     * CDFM et du TGE, plus aucun dossier en cours ni trimestre ouvert ; tout est recontrôlé sous verrou.
     * Le solde du compte sera reporté à la création de l'exercice suivant.
     */
    public ExerciceBudgetaireDTO cloturerExercice(String publicId) {
        ExerciceBudgetaire exercice = rowLocker.lock(repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND)));
        if (exercice.getStatut() != ExerciceStatus.OUVERT) {
            throw new BusinessException(String.format(ErrorMessages.EXERCICE_DEJA_CLOS, exercice.getAnnee()));
        }
        clotureControle.assertExerciceCloturable(exercice);

        exercice.setStatut(ExerciceStatus.CLOS);
        exercice.setDateCloture(LocalDate.now());
        ExerciceBudgetaire saved = repository.save(exercice);
        cloturerTrimestres(saved.getAnnee());

        auditService.logAction("CLOSE_EXERCICE", "EXERCICE_BUDGETAIRE", saved.getPublicId(),
                "Clôture définitive de l'exercice " + saved.getAnnee(), AuditLog.ActionStatus.SUCCESS);
        return mapper.toDto(saved);
    }

    /** Un exercice clos ne garde aucun trimestre ouvrable : les trimestres jamais ouverts sont clôturés (aucun n'est ouvert à ce stade). */
    private void cloturerTrimestres(Integer annee) {
        trimestreRepository.findAllByAnneeOrderByLibelleAsc(annee).stream()
                .filter(t -> t.getStatut() != TrimestreStatut.CLOTURE)
                .forEach(t -> {
                    t.setStatut(TrimestreStatut.CLOTURE);
                    trimestreRepository.save(t);
                });
    }

    private void createDefaultTrimestres(Integer annee) {
        for (int i = 1; i <= 4; i++) {
            Trimestre trimestre = Trimestre.builder()
                    .libelle("T" + i)
                    .annee(annee)
                    .build();
            trimestreRepository.save(trimestre);
        }
    }

    public ExerciceBudgetaireDTO toggleSaisie(String publicId, boolean ouvert) {
        ExerciceBudgetaire entity = repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        entity.setSaisieOuverte(ouvert);
        ExerciceBudgetaire saved = repository.save(entity);
        String actionLabel = ouvert ? "Ouverture" : "Fermeture";
        auditService.logAction(ouvert ? "OPEN_SAISIE" : "CLOSE_SAISIE", "EXERCICE_BUDGETAIRE", saved.getPublicId(),
                actionLabel + " des saisies pour l'exercice " + saved.getAnnee(), AuditLog.ActionStatus.SUCCESS);
        return mapper.toDto(saved);
    }

    public ExerciceBudgetaireDTO updateExercice(String publicId, ExerciceBudgetaireDTO dto) {
        ExerciceBudgetaire entity = repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

        repository.findByAnnee(dto.getAnnee()).ifPresent(existing -> {
            if (!existing.getPublicId().equals(publicId)) {
                throw new BusinessException(String.format(ErrorMessages.EXERCICE_ANNEE_ALREADY_EXISTS, dto.getAnnee()));
            }
        });

        // Le statut et la date de clôture ne s'écrivent que par la clôture (création de l'exercice suivant)
        if (dto.getStatut() != null && dto.getStatut() != entity.getStatut()) {
            throw new BusinessException(ErrorMessages.EXERCICE_STATUT_NON_MODIFIABLE);
        }
        if (!entity.getAnnee().equals(dto.getAnnee())
                && !trimestreRepository.findAllByAnneeOrderByLibelleAsc(entity.getAnnee()).isEmpty()) {
            throw new BusinessException(String.format(ErrorMessages.EXERCICE_ANNEE_TRIMESTRES_EXISTANTS, entity.getAnnee()));
        }
        if (publicId.equals(dto.getReferencePublicId())) {
            throw new BusinessException(ErrorMessages.EXERCICE_REFERENCE_SOI_MEME);
        }

        ExerciceBudgetaire ref = null;
        if (dto.getReferencePublicId() != null) {
            ref = repository.findByPublicId(dto.getReferencePublicId())
                    .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        }

        String avant = decrire(entity);
        entity.setAnnee(dto.getAnnee());
        entity.setLibelle(dto.getLibelle());
        entity.setDateOuverture(dto.getDateOuverture());
        entity.setExerciceReference(ref);

        ExerciceBudgetaire saved = repository.save(entity);
        auditService.logAction("UPDATE", "EXERCICE_BUDGETAIRE", saved.getPublicId(),
                "Mise à jour de l'exercice " + saved.getAnnee() + " — avant : " + avant + " ; après : " + decrire(saved),
                AuditLog.ActionStatus.SUCCESS);
        return mapper.toDto(saved);
    }

    private String decrire(ExerciceBudgetaire e) {
        return "année=" + e.getAnnee() + ", libellé=" + e.getLibelle() + ", ouverture=" + e.getDateOuverture()
                + ", référence=" + (e.getExerciceReference() != null ? e.getExerciceReference().getAnnee() : "aucune");
    }
}


