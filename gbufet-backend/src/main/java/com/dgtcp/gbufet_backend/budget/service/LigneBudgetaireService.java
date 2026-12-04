package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.budget.dto.LigneBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.enums.ActionLigne;
import com.dgtcp.gbufet_backend.budget.mapper.LigneBudgetaireMapper;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.ExerciceBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.budget.repository.TrimestreRepository;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.nomenclature.repository.NomenclatureRepository;
import com.dgtcp.gbufet_backend.organisation.model.Direction;
import com.dgtcp.gbufet_backend.organisation.repository.DirectionRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.persistence.RowLocker;
import com.dgtcp.gbufet_backend.shared.security.DirectionScope;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import com.dgtcp.gbufet_backend.shared.util.ValidationLot;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Saisie des lignes budgétaires : création, modification, suppression, lectures et sommes
 * (le circuit de statut est dans LigneCircuitService, la correction d'un rejet dans CorrectionRejetService).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class LigneBudgetaireService {

        private final LigneBudgetaireRepository repository;
        private final NomenclatureRepository nomenclatureRepository;
        private final DirectionRepository directionRepository;
        private final ExerciceBudgetaireRepository exerciceRepository;
        private final TrimestreRepository trimestreRepository;
        private final LigneBudgetaireMapper mapper;
        private final AuditService auditService;
        private final DirectionScope directionScope;
        private final RowLocker rowLocker;
        private final ExerciceControle exerciceControle;
        private final ValidationLot validationLot;
        private final LigneHistoriqueService historique;
        private final LigneSaisieRegles saisieRegles;

        // Statuts où le contenu d'une ligne reste modifiable (avant soumission à l'OD).
        private static final Set<String> STATUTS_MODIFIABLES = Set.of("D0", "D1");

        // Une ligne saisie (D1) n'est modifiable ou supprimable que par un compte portant cette permission.
        private static final String PERMISSION_REVIEW = "budget:review";

        @Transactional
        public List<LigneBudgetaireDTO> createBulk(List<LigneBudgetaireDTO> dtos) {
                validationLot.verifier(dtos);
                return dtos.stream().map(this::create).collect(Collectors.toList());
        }

        @Transactional
        public LigneBudgetaireDTO create(LigneBudgetaireDTO dto) {
                Nomenclature nom = nomenclatureRepository.findByPublicId(dto.getNomenclature().getPublicId())
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Nomenclature introuvable: " + dto.getNomenclature().getPublicId()));
                saisieRegles.assertNomenclatureImputable(nom);

                Direction dir = directionRepository.findByPublicId(dto.getDirection().getPublicId())
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Direction introuvable: " + dto.getDirection().getPublicId()));
                directionScope.assertCanAccess(dir);

                ExerciceBudgetaire ex = exerciceRepository.findByPublicId(dto.getExercicePublicId())
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Exercice introuvable: " + dto.getExercicePublicId()));

                // Verrou de l'exercice : une clôture (trimestre ou exercice) simultanée attend cette création
                // et la compte, ou la création voit l'exercice clos.
                exerciceControle.assertOuvert(rowLocker.lock(ex));

                // Détermination du statut initial selon les permissions de l'utilisateur capturant
                saisieRegles.assertSaisieOuverte(ex);

                LigneBudgetaire entity = saisieRegles.construireLigne(dto, nom, dir, ex, saisieRegles.statutInitial());

                LigneBudgetaire saved = repository.save(entity);
                historique.enregistrer(saved, ActionLigne.CREATION, null, null);
                auditService.logAction("CREATE", "LIGNE_BUDGETAIRE", saved.getPublicId(),
                                "Création ligne budgétaire pour nomenclature: " + nom.getCode()
                                                + " | Montant prévisionnel: " + saved.getMontantPrevisionnel() + " FCFA",
                                AuditLog.ActionStatus.SUCCESS);
                return mapper.toDto(saved);
        }

        @Transactional
        public void delete(String publicId) {
                LigneBudgetaire ligne = rowLocker.lock(repository.findByPublicId(publicId)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND)));
                directionScope.assertCanAccess(ligne.getDirection());
                if (ligne.getLigneOrigine() != null) {
                        throw new BusinessException(ErrorMessages.LIGNE_CORRECTION_NON_SUPPRIMABLE);
                }
                assertSaisieNonReservee(ligne);
                exerciceControle.assertOuvert(ligne.getExercice());
                String code = ligne.getStatut().getCode();
                if (!STATUTS_MODIFIABLES.contains(code)) {
                        throw new BusinessException(ErrorMessages.LIGNE_NOT_DRAFT);
                }
                // Un brouillon (D0) reste privé à sa direction, comme à la lecture ; D1 est filtré par assertSaisieNonReservee
                if ("D0".equals(code) && !ligne.getDirection().getPublicId().equals(directionScope.currentUserDirectionPublicIdOrNull())) {
                        throw new AccessDeniedException(ErrorMessages.DIRECTION_SCOPE_DENIED);
                }
                historique.supprimerPour(ligne);
                repository.delete(ligne);
                auditService.logAction("DELETE", "LIGNE_BUDGETAIRE", publicId,
                                "Suppression ligne: " + ligne.getNomenclature().getCode()
                                                + " | Montant prévisionnel supprimé: " + LigneSaisieRegles.montantOuZero(ligne.getMontantPrevisionnel()) + " FCFA",
                                AuditLog.ActionStatus.SUCCESS);
        }

        @Transactional(readOnly = true)
        public List<LigneBudgetaireDTO> getByExercice(String exercicePublicId, String directionPublicId) {
                ExerciceBudgetaire ex = exerciceRepository.findByPublicId(exercicePublicId)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

                return versDtos(repository.findVisibles(ex, filtreDirection(directionPublicId),
                                directionScope.currentUserDirectionPublicIdOrNull()));
        }

        @Transactional(readOnly = true)
        public Page<LigneBudgetaireDTO> getByExercice(String exercicePublicId, Pageable pageable,
                        String directionPublicId) {
                ExerciceBudgetaire ex = exerciceRepository.findByPublicId(exercicePublicId)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

                Page<LigneBudgetaire> page = repository.findVisibles(ex, filtreDirection(directionPublicId),
                                directionScope.currentUserDirectionPublicIdOrNull(), pageable);
                return new org.springframework.data.domain.PageImpl<>(versDtos(page.getContent()),
                                page.getPageable(), page.getTotalElements());
        }

        /** DTO des lignes, avec pour chaque ligne rejetée la correction qui lui a été apportée (une requête). */
        private List<LigneBudgetaireDTO> versDtos(List<LigneBudgetaire> lignes) {
                List<LigneBudgetaire> rejetees = lignes.stream()
                                .filter(l -> LigneSaisieRegles.STATUTS_REJET.contains(l.getStatut().getCode())).toList();
                Map<String, String> corrections = rejetees.isEmpty() ? Map.of()
                                : repository.findCorrections(rejetees).stream()
                                                .collect(Collectors.toMap(r -> (String) r[0], r -> (String) r[1]));
                // Origine des lignes de correction, résolue en une requête (sans charger chaque origine)
                List<LigneBudgetaire> corrigees = lignes.stream().filter(l -> l.getLigneOrigine() != null).toList();
                Map<String, String> origines = corrigees.isEmpty() ? Map.of()
                                : repository.findOrigines(corrigees).stream()
                                                .collect(Collectors.toMap(r -> (String) r[0], r -> (String) r[1]));
                return lignes.stream().map(l -> {
                        LigneBudgetaireDTO dto = mapper.toDto(l);
                        dto.setCorrectionPublicId(corrections.get(l.getPublicId()));
                        dto.setLigneOriginePublicId(origines.get(l.getPublicId()));
                        return dto;
                }).collect(Collectors.toList());
        }

        /**
         * Direction à filtrer (null = toutes), après cloisonnement : un utilisateur sans périmètre
         * global est ramené à sa direction. Les brouillons (D0) ne sont visibles que des membres
         * de leur direction (ex. AFM et CDFM, rattachés à la DAM, voient les D0 de la DAM).
         */
        private Direction filtreDirection(String directionPublicId) {
                String effectif = directionScope.resolveFilter(directionPublicId);
                if (effectif == null) return null;
                return directionRepository.findByPublicId(effectif)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        }

        @Transactional
        public LigneBudgetaireDTO update(String publicId, LigneBudgetaireDTO dto) {
                LigneBudgetaire entity = rowLocker.lock(repository.findByPublicId(publicId)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND)));

                Nomenclature nom = nomenclatureRepository.findByPublicId(dto.getNomenclature().getPublicId())
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
                saisieRegles.assertNomenclatureImputable(nom);

                Direction dir = directionRepository.findByPublicId(dto.getDirection().getPublicId())
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

                ExerciceBudgetaire ex = exerciceRepository.findByPublicId(dto.getExercicePublicId())
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

                directionScope.assertCanAccess(entity.getDirection());
                directionScope.assertCanAccess(dir);
                assertSaisieNonReservee(entity);

                // Exercice actuel et exercice de destination doivent être ouverts et accepter la saisie
                for (ExerciceBudgetaire concerne : new java.util.LinkedHashSet<>(List.of(entity.getExercice(), ex))) {
                        exerciceControle.assertOuvert(concerne);
                        saisieRegles.assertSaisieOuverte(concerne);
                }

                // Une ligne soumise à l'OD (D2+) ou rejetée n'est plus modifiable,
                // rattachement (direction / exercice) compris
                assertModifiable(entity);

                // Refus avant toute modification de l'entité
                saisieRegles.assertTrimestresFournis(dto.getTrimestrePublicIds());
                // Une correction reste dans la direction et l'exercice de la ligne rejetée
                if (entity.getLigneOrigine() != null
                                && (!entity.getDirection().getId().equals(dir.getId())
                                                || !entity.getExercice().getId().equals(ex.getId()))) {
                        throw new BusinessException(ErrorMessages.LIGNE_CORRECTION_RATTACHEMENT);
                }
                long montantAvant = LigneSaisieRegles.montantOuZero(entity.getMontantPrevisionnel());

                entity.setNomenclature(nom);
                entity.setDirection(dir);
                entity.setExercice(ex);
                entity.setQuantite(dto.getQuantite());
                entity.setPrixUnitaire(dto.getPrixUnitaire());
                entity.setJustification(dto.getJustification());
                entity.setNomActivite(dto.getNomActivite());
                entity.setIsHorsBudget(dto.getIsHorsBudget() != null ? dto.getIsHorsBudget() : false);

                entity.getTrimestres().clear();
                saisieRegles.rattacherTrimestres(entity, ex, dto.getTrimestrePublicIds());

                // Le statut n'est jamais modifiable ici : uniquement via changerStatut / bulkChangerStatut,
                // qui appliquent le circuit de validation (TRANSITIONS).

                entity.setMontantPrevisionnel(saisieRegles.calculerMontant(dto));

                LigneBudgetaire saved = repository.save(entity);
                historique.enregistrer(saved, ActionLigne.MODIFICATION, saved.getStatut().getCode(), null);
                auditService.logAction("UPDATE", "LIGNE_BUDGETAIRE", saved.getPublicId(),
                                "Mise à jour ligne budgétaire pour nomenclature: " + nom.getCode()
                                                + " | Montant prévisionnel: " + montantAvant + " -> " + saved.getMontantPrevisionnel() + " FCFA",
                                AuditLog.ActionStatus.SUCCESS);
                LigneBudgetaireDTO resultat = mapper.toDto(saved);
                if (saved.getLigneOrigine() != null) {
                        resultat.setLigneOriginePublicId(saved.getLigneOrigine().getPublicId());
                }
                return resultat;
        }

        /** Une ligne saisie (D1) n'est modifiable ou supprimable que par un compte portant budget:review. */
        private void assertSaisieNonReservee(LigneBudgetaire ligne) {
                if (ligne.getStatut() != null && "D1".equals(ligne.getStatut().getCode()) && !saisieRegles.aPermission(PERMISSION_REVIEW)) {
                        throw new AccessDeniedException(ErrorMessages.LIGNE_SAISIE_RESERVEE);
                }
        }

        private void assertModifiable(LigneBudgetaire ligne) {
                if (ligne.getStatut() == null || !STATUTS_MODIFIABLES.contains(ligne.getStatut().getCode())) {
                        throw new BusinessException(ErrorMessages.LIGNE_NOT_EDITABLE);
                }
        }

        @Transactional(readOnly = true)
        public Long getSumAnnuelle(String directionPublicId, String exercicePublicId, List<String> statusCodes) {
                directionPublicId = directionScope.resolveFilter(directionPublicId);
                Direction dir = (directionPublicId == null || directionPublicId.trim().isEmpty()) 
                                ? null : directionRepository.findByPublicId(directionPublicId).orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

                ExerciceBudgetaire ex = exerciceRepository.findByPublicId(exercicePublicId)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
                Long sum = repository.sumBudgetAnnuel(dir, ex, statusCodes, directionScope.currentUserDirectionPublicIdOrNull());
                return sum != null ? sum : 0L;
        }

        @Transactional(readOnly = true)
        public Long getSumTrimestre(String directionPublicId, String exercicePublicId, String trimestrePublicId, List<String> statusCodes) {
                directionPublicId = directionScope.resolveFilter(directionPublicId);
                Direction dir = (directionPublicId == null || directionPublicId.trim().isEmpty()) 
                                ? null : directionRepository.findByPublicId(directionPublicId).orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));

                ExerciceBudgetaire ex = exerciceRepository.findByPublicId(exercicePublicId)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
                
                // Si pas de trimestre spécifié (Tous les trimestres), on renvoie la somme annuelle
                String ownDirection = directionScope.currentUserDirectionPublicIdOrNull();
                if (trimestrePublicId == null || trimestrePublicId.trim().isEmpty()) {
                        Long total = repository.sumBudgetAnnuel(dir, ex, statusCodes, ownDirection);
                        return total != null ? total : 0L;
                }

                Trimestre tri = trimestreRepository.findByPublicId(trimestrePublicId)
                                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.TRIMESTRE_NOT_FOUND));
                
                Long sum = repository.sumBudgetTrimestre(dir, ex, tri, statusCodes, ownDirection);
                return sum != null ? sum : 0L;
        }
}
