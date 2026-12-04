package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.budget.dto.LigneBudgetaireDTO;
import com.dgtcp.gbufet_backend.budget.mapper.LigneBudgetaireMapper;
import com.dgtcp.gbufet_backend.budget.model.BudgetStatus;
import com.dgtcp.gbufet_backend.budget.model.ExerciceBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.BudgetStatusRepository;
import com.dgtcp.gbufet_backend.budget.repository.TrimestreRepository;
import com.dgtcp.gbufet_backend.nomenclature.enums.NomenclatureVersionStatut;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.organisation.model.Direction;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.util.CalculMontants;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Règles de saisie d'une ligne budgétaire partagées par la saisie, la correction d'un rejet et le circuit :
 * imputation, trimestres, montant, ouverture des saisies, statut initial et construction de l'entité.
 */
@Component
@RequiredArgsConstructor
public class LigneSaisieRegles {

        // Rejets : permis même sur un exercice clos, comme aux liquidations.
        public static final Set<String> STATUTS_REJET = Set.of("D3B", "D4B");

        // Saisies fermées : seuls les comptes portant cette permission peuvent encore saisir.
        private static final String PERMISSION_SAISIE_HORS_DELAI = "saisie:hors-delai";

        private final BudgetStatusRepository statusRepository;
        private final TrimestreRepository trimestreRepository;
        private final LigneBudgetaireMapper mapper;

        public static long montantOuZero(Long montant) {
                return montant != null ? montant : 0L;
        }

        /**
         * Une ligne s'impute sur une ligne de la version ACTIVE (niveau 3), comme le propose l'écran de saisie
         * (article, paragraphe, ligne) ; ni élément d'une version archivée ou en brouillon, ni article ou paragraphe.
         */
        public void assertNomenclatureImputable(Nomenclature nom) {
                if (nom.getVersion().getStatut() != NomenclatureVersionStatut.ACTIVE) {
                        throw new BusinessException(
                                        String.format(ErrorMessages.LIGNE_NOMENCLATURE_VERSION_INACTIVE, nom.getCode()));
                }
                if (nom.getNiveau() == null || nom.getNiveau() != 3) {
                        throw new BusinessException(
                                        String.format(ErrorMessages.LIGNE_NOMENCLATURE_NIVEAU, nom.getCode()));
                }
        }

        /** Une ligne sans trimestre est refusée (l'écran l'interdit déjà) : les trimestres portent le calendrier d'exécution. */
        public void assertTrimestresFournis(List<String> trimestrePublicIds) {
                if (trimestrePublicIds == null || trimestrePublicIds.isEmpty()) {
                        throw new BusinessException(ErrorMessages.LIGNE_TRIMESTRE_REQUIS);
                }
        }

        /** Trimestres de la même année que l'exercice et non clôturés ; au moins un est exigé. */
        public void rattacherTrimestres(LigneBudgetaire entity, ExerciceBudgetaire ex, List<String> trimestrePublicIds) {
                assertTrimestresFournis(trimestrePublicIds);
                for (String triId : trimestrePublicIds) {
                        Trimestre tri = trimestreRepository.findByPublicId(triId)
                                        .orElseThrow(() -> new ResourceNotFoundException(
                                                        ErrorMessages.TRIMESTRE_NOT_FOUND));
                        LigneTrimestreRegles.verifier(tri, ex);
                        entity.getTrimestres().add(tri);
                }
        }

        /**
         * Montant =quantité × prix unitaire, toujours recalculé côté serveur :
         * le montantPrevisionnel envoyé par le client est ignoré.
         * Calcul décimal exact, arrondi au franc le plus proche (le produit en double
         * tronqué donnait 2,3 × 100 = 229).
         */
        public long calculerMontant(LigneBudgetaireDTO dto) {
                double quantite = dto.getQuantite() != null ? dto.getQuantite() : 0d;
                long prixUnitaire = dto.getPrixUnitaire() != null ? dto.getPrixUnitaire() : 0L;
                if (quantite < 0 || prixUnitaire < 0) {
                        throw new BusinessException(ErrorMessages.QUANTITE_PRIX_NEGATIFS);
                }
                return CalculMontants.multiplier(quantite, prixUnitaire);
        }

        /** Le compte courant porte-t-il cette permission (rôle principal et rôles additionnels compris) ? */
        public boolean aPermission(String permission) {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                return auth != null && auth.getAuthorities().stream()
                                .anyMatch(a -> permission.equals(a.getAuthority()));
        }

        /** Saisies fermées : seuls les comptes portant saisie:hors-delai peuvent encore créer, modifier ou soumettre (D0 → D1). */
        public void assertSaisieOuverte(ExerciceBudgetaire ex) {
                if (!ex.isSaisieOuverte() && !aPermission(PERMISSION_SAISIE_HORS_DELAI)) {
                        throw new BusinessException("Les saisies budgétaires sont actuellement fermées. Contactez l'administrateur du budget.");
                }
        }

        /** Un compte portant saisie:hors-delai saisit directement au statut D1, sinon D0 (Brouillon). */
        public BudgetStatus statutInitial() {
                final String code = aPermission(PERMISSION_SAISIE_HORS_DELAI) ? "D1" : "D0";
                return statusRepository.findByCode(code)
                                .orElseThrow(() -> new ResourceNotFoundException(String.format(ErrorMessages.STATUT_NOT_FOUND, code)));
        }

        /** Entité commune à la création et à la correction : valeurs saisies, rattachements, trimestres et montant. */
        public LigneBudgetaire construireLigne(LigneBudgetaireDTO dto, Nomenclature nom, Direction dir,
                        ExerciceBudgetaire ex, BudgetStatus statut) {
                LigneBudgetaire ligne = mapper.toEntity(dto);
                ligne.setNomenclature(nom);
                ligne.setDirection(dir);
                ligne.setExercice(ex);
                ligne.setStatut(statut);
                rattacherTrimestres(ligne, ex, dto.getTrimestrePublicIds());
                ligne.setMontantPrevisionnel(calculerMontant(dto));
                return ligne;
        }
}
