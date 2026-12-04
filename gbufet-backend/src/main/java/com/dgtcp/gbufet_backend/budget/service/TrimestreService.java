package com.dgtcp.gbufet_backend.budget.service;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.dto.TrimestreDTO;
import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.mapper.TrimestreMapper;
import com.dgtcp.gbufet_backend.budget.model.BudgetStatus;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.repository.ExerciceBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.BudgetStatusRepository;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.TrimestreRepository;
import com.dgtcp.gbufet_backend.cloture.service.ClotureControle;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.util.CalculMontants;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@RequiredArgsConstructor
@Transactional
public class TrimestreService {

    private static final Logger log = LoggerFactory.getLogger(TrimestreService.class);

    private final TrimestreRepository repository;
    private final LigneBudgetaireRepository ligneRepository;
    private final BudgetStatusRepository statusRepository;
    private final TrimestreMapper mapper;
    private final AuditService auditService;
    private final RowLocker rowLocker;
    private final ExerciceBudgetaireRepository exerciceRepository;
    private final ExerciceControle exerciceControle;
    private final ClotureControle clotureControle;

    @Transactional(readOnly = true)
    public List<TrimestreDTO> getAllByAnnee(Integer annee) {
        return repository.findAllByAnneeOrderByLibelleAsc(annee).stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    public TrimestreDTO ouvrir(String publicId) {
        Trimestre trimestre = repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.TRIMESTRE_NOT_FOUND));
        // Verrou sur l'exercice (puis sur le trimestre, relu à jour) avant de contrôler l'existence d'un trimestre
        // ouvert : deux ouvertures simultanées ne peuvent pas réussir toutes les deux.
        ExerciceBudgetaire exercice = rowLocker.lock(exerciceDe(trimestre));
        exerciceControle.assertOuvert(exercice);
        rowLocker.lock(trimestre);

        if (trimestre.getStatut() == TrimestreStatut.CLOTURE) {
            throw new BusinessException("Ce trimestre est clôturé définitivement et ne peut plus être ouvert.");
        }
        if (trimestre.getStatut() == TrimestreStatut.OUVERT) {
            throw new BusinessException("Ce trimestre est déjà ouvert.");
        }
        if (repository.existsByAnneeAndStatut(trimestre.getAnnee(), TrimestreStatut.OUVERT)) {
            throw new BusinessException("Un trimestre est déjà ouvert pour cette année. Clôturez-le avant d'en ouvrir un autre.");
        }

        // Ordre imposé : un trimestre ouvert avant ses précédents les rendrait impossibles à clôturer
        // (la clôture est refusée quand le trimestre suivant est déjà clos).
        Integer numero = numero(trimestre);
        repository.findAllByAnneeOrderByLibelleAsc(trimestre.getAnnee()).stream()
                .filter(t -> numero != null && numero(t) != null && numero(t) < numero)
                .filter(t -> t.getStatut() != TrimestreStatut.CLOTURE)
                .findFirst()
                .ifPresent(t -> {
                    throw new BusinessException(String.format(
                            ErrorMessages.TRIMESTRE_OUVERTURE_PRECEDENT_NON_CLOS, t.getLibelle()));
                });

        trimestre.setStatut(TrimestreStatut.OUVERT);
        Trimestre saved = repository.save(trimestre);

        auditService.logAction("OUVRIR", "TRIMESTRE", publicId,
                "Ouverture du trimestre " + trimestre.getLibelle(),
                AuditLog.ActionStatus.SUCCESS);

        return mapper.toDto(saved);
    }

    public TrimestreDTO cloturer(String publicId) {
        Trimestre trimestre = repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.TRIMESTRE_NOT_FOUND));
        // Verrous avant tout contrôle, exercice puis trimestre (même ordre que l'ouverture et les saisies) : deux
        // clôtures simultanées ne reportent pas deux fois le reliquat, et une création de ligne, de liquidation
        // ou d'aménagement en cours est attendue puis comptée.
        exerciceControle.assertOuvert(rowLocker.lock(exerciceDe(trimestre)));
        rowLocker.lock(trimestre);

        if (trimestre.getStatut() == TrimestreStatut.CLOTURE) {
            throw new BusinessException("Ce trimestre est déjà clôturé définitivement.");
        }
        if (trimestre.getStatut() == TrimestreStatut.INACTIF) {
            throw new BusinessException("Ce trimestre n'a jamais été ouvert. Impossible de le clôturer.");
        }

        Optional<Trimestre> suivant = trimestreSuivant(trimestre);
        suivant.ifPresent(rowLocker::lock);
        if (suivant.isPresent() && suivant.get().getStatut() == TrimestreStatut.CLOTURE) {
            throw new BusinessException(String.format(ErrorMessages.TRIMESTRE_CLOTURE_SUIVANT_CLOS,
                    suivant.get().getLibelle()));
        }

        // Tout doit être vidé (lignes, liquidations, aménagements) et le CDFM doit avoir visé : le visa
        // n'étant qu'une attestation, les dossiers en cours sont recomptés ici, sous verrou.
        clotureControle.assertTrimestreCloturable(trimestre);

        // Report automatique avant clôture (T4 exclu)
        int lignesReportees;
        try {
            lignesReportees = suivant.isPresent() ? reporterVersTrimestreSuivant(trimestre, suivant.get()) : 0;
        } catch (BusinessException | ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Erreur lors du report automatique à la clôture du trimestre {}: {}", trimestre.getLibelle(), e.getMessage(), e);
            throw new BusinessException(ErrorMessages.TRIMESTRE_REPORT_ERREUR);
        }

        trimestre.setStatut(TrimestreStatut.CLOTURE);
        Trimestre saved = repository.save(trimestre);

        auditService.logAction("CLOTURER", "TRIMESTRE", publicId,
                "Clôture définitive du trimestre " + trimestre.getLibelle()
                + " — " + lignesReportees + " ligne(s) reportée(s)",
                AuditLog.ActionStatus.SUCCESS);

        return mapper.toDto(saved);
    }

    /** Exercice de l'année du trimestre (créé avec lui). */
    private ExerciceBudgetaire exerciceDe(Trimestre trimestre) {
        return exerciceRepository.findByAnnee(trimestre.getAnnee())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
    }

    /** Numéro du trimestre (1 à 4) d'après son libellé « T1 »… ; null si le libellé n'en contient pas. */
    private Integer numero(Trimestre trimestre) {
        return trimestre.numero();
    }

    /** Trimestre suivant de la même année ; vide pour T4 ou s'il n'existe pas. */
    private Optional<Trimestre> trimestreSuivant(Trimestre trimestre) {
        Integer numTri = numero(trimestre);
        if (numTri == null || numTri >= 4) return Optional.empty(); // T4 : aucun report
        String prefix = trimestre.getLibelle().replaceAll("[0-9]", ""); // "T"
        return repository.findByLibelleAndAnnee(prefix + (numTri + 1), trimestre.getAnnee());
    }

    private int reporterVersTrimestreSuivant(Trimestre trimestre, Trimestre nextTri) {
        String libelle = trimestre.getLibelle(); // ex: "T1", "T2", "T3"
        String nextLibelle = nextTri.getLibelle();
        BudgetStatus statusD4A = statusRepository.findByCode("D4A")
                .orElseThrow(() -> new ResourceNotFoundException("Statut D4A introuvable"));

        // Verrouillage de toutes les lignes (sources et destinations) par identifiant croissant, avant
        // tout calcul : les montants sont relus à jour et deux opérations ne s'entrecroisent pas.
        List<LigneBudgetaire> lignes = ligneRepository.findAllD4AByTrimestre(trimestre);
        Map<Long, LigneBudgetaire> aVerrouiller = new TreeMap<>();
        for (LigneBudgetaire ligne : lignes) {
            aVerrouiller.put(ligne.getId(), ligne);
            trouverDestination(ligne, nextTri).ifPresent(d -> aVerrouiller.put(d.getId(), d));
        }
        Set<Long> verrouillees = new HashSet<>(aVerrouiller.keySet());
        aVerrouiller.values().forEach(rowLocker::lock);

        int compteur = 0;
        for (LigneBudgetaire ligne : lignes) {
            if (!"D4A".equals(ligne.getStatut().getCode())) continue; // changée avant le verrou

            long previsionnel = ligne.getMontantPrevisionnel() != null ? ligne.getMontantPrevisionnel() : 0L;
            long execute = ligne.getMontantExecute() != null ? ligne.getMontantExecute() : 0L;
            long reliquat = CalculMontants.retirer(previsionnel, execute);

            if (reliquat <= 0) continue;

            LigneBudgetaire dest = trouverDestination(ligne, nextTri).orElse(null);
            // Même enregistrement sur les deux trimestres : le reliquat y est déjà, rien à déplacer.
            if (dest != null && dest.getId().equals(ligne.getId())) continue;
            if (dest != null && !verrouillees.contains(dest.getId())) {
                // Apparue depuis le calcul des destinations : verrouillée avant lecture de ses montants.
                rowLocker.lock(dest);
                verrouillees.add(dest.getId());
                if (!"D4A".equals(dest.getStatut().getCode())) {
                    throw new BusinessException(ErrorMessages.TRIMESTRE_REPORT_DESTINATION_MODIFIEE);
                }
            }

            // Le reliquat est déplacé, pas dupliqué : la ligne du trimestre clôturé garde seulement
            // ce qui a été liquidé (disponible nul), le total annuel est conservé.
            ligne.setMontantPrevisionnel(execute);
            ligne.setJustification((ligne.getJustification() != null ? ligne.getJustification() : "")
                    + "\n[Report " + String.format("%,d", reliquat) + " FCFA vers " + nextLibelle + "]");
            ligneRepository.save(ligne);

            if (dest != null) {
                long destPrev = dest.getMontantPrevisionnel() != null ? dest.getMontantPrevisionnel() : 0L;
                dest.setMontantPrevisionnel(CalculMontants.ajouter(destPrev, reliquat));
                String comment = "\n[Report " + String.format("%,d", reliquat) + " FCFA de " + libelle + "]";
                dest.setJustification((dest.getJustification() != null ? dest.getJustification() : "") + comment);
                dest = ligneRepository.save(dest);
            } else {
                LigneBudgetaire newLigne = LigneBudgetaire.builder()
                        .nomActivite(ligne.getNomActivite())
                        .nomenclature(ligne.getNomenclature())
                        .direction(ligne.getDirection())
                        .exercice(ligne.getExercice())
                        .statut(statusD4A)
                        .montantPrevisionnel(reliquat)
                        .montantInitial(0L) // créée par le report : tout son montant est un aménagement
                        // Même mention que sur une ligne existante : affichée en étiquette à l'écran
                        .justification("[Report " + String.format("%,d", reliquat) + " FCFA de " + libelle + "]")
                        .isHorsBudget(ligne.getIsHorsBudget() != null ? ligne.getIsHorsBudget() : false)
                        .build();
                newLigne.getTrimestres().add(nextTri);
                dest = ligneRepository.save(newLigne);
                verrouillees.add(dest.getId());
            }

            auditService.logAction("REPORTER", "LIGNE_BUDGETAIRE", ligne.getPublicId(),
                    "Report de " + reliquat + " FCFA de " + libelle + " vers " + nextLibelle
                    + " — ligne source " + ligne.getPublicId() + ", ligne de destination " + dest.getPublicId(),
                    AuditLog.ActionStatus.SUCCESS);
            compteur++;
        }

        return compteur;
    }

    /** Ligne D4A du trimestre suivant désignant la même ligne budgétaire (activité comparée sans casse ni espaces superflus). */
    private Optional<LigneBudgetaire> trouverDestination(LigneBudgetaire source, Trimestre nextTri) {
        return ligneRepository.findForReport(source.getNomenclature(), source.getDirection(),
                        source.getExercice(), nextTri).stream()
                .filter(candidate -> AmenagementRegles.memeLigne(source, candidate))
                .findFirst();
    }

    @Transactional(readOnly = true)
    public Trimestre findEntityByPublicId(String publicId) {
        return repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.TRIMESTRE_NOT_FOUND));
    }
}
