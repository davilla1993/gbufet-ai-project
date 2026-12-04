package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.dto.AmenagementBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.enums.StatutAmenagement;
import com.dgtcp.gbufet_backend.budget.enums.TypeAmenagement;
import com.dgtcp.gbufet_backend.budget.mapper.AmenagementBudgetaireMapper;
import com.dgtcp.gbufet_backend.budget.model.AmenagementBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.repository.AmenagementBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.ExerciceBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.security.DirectionScope;
import com.dgtcp.gbufet_backend.shared.util.CalculMontants;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import com.dgtcp.gbufet_backend.shared.util.Limites;
import com.dgtcp.gbufet_backend.shared.util.Montants;
import com.dgtcp.gbufet_backend.shared.workflow.PropreDossierAuditor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AmenagementBudgetaireService {

    private final AmenagementBudgetaireRepository repository;
    private final AmenagementBudgetaireMapper mapper;
    private final LigneBudgetaireRepository ligneRepository;
    private final ExerciceBudgetaireRepository exerciceRepository;
    private final UserRepository userRepository;
    private final BudgetExecutionService budgetExecutionService;
    private final DirectionScope directionScope;
    private final PropreDossierAuditor propreDossierAuditor;
    private final RowLocker rowLocker;
    private final ExerciceControle exerciceControle;
    private final AuditService auditService;

    public AmenagementBudgetaireDTO creer(AmenagementBudgetaireDTO dto) {
        LigneBudgetaire source = ligneRepository.findByPublicId(dto.getSourcePublicId())
                .orElseThrow(() -> new ResourceNotFoundException("Ligne source introuvable"));
        LigneBudgetaire cible = ligneRepository.findByPublicId(dto.getCiblePublicId())
                .orElseThrow(() -> new ResourceNotFoundException("Ligne cible introuvable"));

        ExerciceBudgetaire exercice = exerciceRepository.findByPublicId(dto.getExercicePublicId())
                .orElseThrow(() -> new ResourceNotFoundException("Exercice introuvable"));

        // Verrou de l'exercice : une clôture simultanée attend cette demande et la compte
        exerciceControle.assertOuvert(rowLocker.lock(exercice));
        validerDemande(dto, source, cible, exercice);

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        String soumisParNom = userRepository.findByUsername(username)
                .map(u -> u.getFirstName() + " " + u.getLastName())
                .orElse(username);

        AmenagementBudgetaire entity = AmenagementBudgetaire.builder()
                .type(dto.getType())
                .statut(StatutAmenagement.EN_ATTENTE_OD)
                .sourceLigne(source)
                .cibleLigne(cible)
                .montant(dto.getMontant())
                .nouvelleQuantiteSource(dto.getNouvelleQuantiteSource())
                .nouvelleQuantiteCible(dto.getNouvelleQuantiteCible())
                .soumisParNom(soumisParNom)
                .exercice(exercice)
                .build();

        AmenagementBudgetaire saved = repository.save(entity);
        auditService.logAction("CREATE", "AMENAGEMENT_BUDGETAIRE", saved.getPublicId(),
                "Soumission aménagement " + saved.getType() + " de " + saved.getMontant() + " FCFA : "
                        + source.getNomenclature().getCode() + " -> " + cible.getNomenclature().getCode(),
                AuditLog.ActionStatus.SUCCESS);
        return mapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public Page<AmenagementBudgetaireDTO> getAll(String exercicePublicId, String type, String statut, Pageable pageable) {
        ExerciceBudgetaire exercice = exerciceRepository.findByPublicId(exercicePublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Exercice introuvable"));

        TypeAmenagement t = (type != null && !type.isBlank()) ? TypeAmenagement.valueOf(type) : null;
        StatutAmenagement s = (statut != null && !statut.isBlank()) ? StatutAmenagement.valueOf(statut) : null;

        Page<AmenagementBudgetaire> page;
        if (t != null && s != null) {
            page = repository.findByExerciceAndTypeAndStatutOrderByCreatedAtDesc(exercice, t, s, pageable);
        } else if (t != null) {
            page = repository.findByExerciceAndTypeOrderByCreatedAtDesc(exercice, t, pageable);
        } else if (s != null) {
            page = repository.findByExerciceAndStatutOrderByCreatedAtDesc(exercice, s, pageable);
        } else {
            page = repository.findByExerciceOrderByCreatedAtDesc(exercice, pageable);
        }
        return page.map(mapper::toDto);
    }

    public void approuver(String publicId) {
        AmenagementBudgetaire a = rowLocker.lock(findByPublicId(publicId));
        if (a.getStatut() != StatutAmenagement.EN_ATTENTE_OD) {
            throw new BusinessException("Cet aménagement ne peut plus être approuvé (statut: " + a.getStatut() + ")");
        }
        propreDossierAuditor.verifier(a, "AMENAGEMENT_BUDGETAIRE", a.getPublicId(), ErrorMessages.PROPRE_DOSSIER_INTERDIT, "cet aménagement");
        // L'exercice a pu être clos depuis la soumission ; seul le rejet reste permis
        exerciceControle.assertOuvert(a.getExercice());

        switch (a.getType()) {
            case VIREMENT_CREDIT -> budgetExecutionService.virementCredit(
                    a.getSourceLigne().getPublicId(),
                    a.getCibleLigne().getPublicId(),
                    a.getMontant()
            );
            case VIREMENT_INTRA_LIGNE -> budgetExecutionService.virementIntraLigne(
                    a.getSourceLigne().getPublicId(),
                    a.getCibleLigne().getPublicId(),
                    a.getMontant(),
                    a.getNouvelleQuantiteSource(),
                    a.getNouvelleQuantiteCible()
            );
        }

        a.setStatut(StatutAmenagement.APPROUVE);
        repository.save(a);
        auditService.logAction("APPROVE", "AMENAGEMENT_BUDGETAIRE", a.getPublicId(),
                "Approbation aménagement " + a.getType() + " de " + a.getMontant() + " FCFA",
                AuditLog.ActionStatus.SUCCESS);
    }

    public void rejeter(String publicId, String motif) {
        if (motif == null || motif.isBlank()) {
            throw new BusinessException("Le motif de rejet est obligatoire");
        }
        Limites.assertMotifValide(motif);
        AmenagementBudgetaire a = rowLocker.lock(findByPublicId(publicId));
        if (a.getStatut() != StatutAmenagement.EN_ATTENTE_OD) {
            throw new BusinessException("Cet aménagement ne peut plus être rejeté (statut: " + a.getStatut() + ")");
        }
        a.setStatut(StatutAmenagement.REJETE);
        a.setMotifRejet(motif.trim());
        repository.save(a);
        auditService.logAction("REJECT", "AMENAGEMENT_BUDGETAIRE", a.getPublicId(),
                "Rejet aménagement " + a.getType() + " de " + a.getMontant() + " FCFA | Motif: " + motif.trim(),
                AuditLog.ActionStatus.SUCCESS);
    }

    /**
     * Contrôles à la soumission (miroir du formulaire). Ils sont rejoués à l'approbation
     * par BudgetExecutionService, le disponible ayant pu évoluer entre-temps.
     */
    private void validerDemande(AmenagementBudgetaireDTO dto, LigneBudgetaire source, LigneBudgetaire cible,
                                ExerciceBudgetaire exercice) {
        if (dto.getType() == null) {
            throw new BusinessException("Le type d'aménagement est obligatoire.");
        }
        directionScope.assertCanAccess(source.getDirection());
        directionScope.assertCanAccess(cible.getDirection());

        if (dto.getMontant() == null || dto.getMontant() <= 0) {
            throw new BusinessException(ErrorMessages.MONTANT_MUST_BE_POSITIVE);
        }
        if (source.getPublicId().equals(cible.getPublicId())) {
            throw new BusinessException("La ligne source et la ligne cible doivent être différentes.");
        }
        if (!source.getExercice().getPublicId().equals(exercice.getPublicId())
                || !cible.getExercice().getPublicId().equals(exercice.getPublicId())) {
            throw new BusinessException("Les deux lignes doivent appartenir à l'exercice de l'aménagement.");
        }
        if (!"D4A".equals(source.getStatut().getCode()) || !"D4A".equals(cible.getStatut().getCode())) {
            throw new BusinessException("Les deux lignes doivent être validées (D4A) pour effectuer un virement.");
        }
        if (dto.getType() == TypeAmenagement.VIREMENT_CREDIT) {
            AmenagementRegles.verifierVirementCredit(source, cible);
        }
        if (dto.getType() == TypeAmenagement.VIREMENT_INTRA_LIGNE) {
            AmenagementRegles.verifierReaffectation(source, cible);
            if ((dto.getNouvelleQuantiteSource() != null && dto.getNouvelleQuantiteSource() < 0)
                    || (dto.getNouvelleQuantiteCible() != null && dto.getNouvelleQuantiteCible() < 0)) {
                throw new BusinessException(ErrorMessages.QUANTITE_PRIX_NEGATIFS);
            }
        }

        long execute = source.getMontantExecute() != null ? source.getMontantExecute() : 0L;
        long disponible = CalculMontants.retirer(source.getMontantPrevisionnel(), execute);
        if (dto.getMontant() > disponible) {
            throw new BusinessException(String.format(ErrorMessages.MONTANT_INSUFFISANT, Montants.format(disponible), Montants.format(dto.getMontant())));
        }
    }

    private AmenagementBudgetaire findByPublicId(String publicId) {
        return repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Aménagement introuvable"));
    }
}