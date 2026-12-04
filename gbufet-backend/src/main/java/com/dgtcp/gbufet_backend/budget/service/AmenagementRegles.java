package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.budget.enums.TrimestreStatut;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Règles qui séparent les deux aménagements budgétaires.
 *
 * <p>Une « ligne » au sens métier = même compte (nomenclature), même direction, même activité ;
 * ses enregistrements ne diffèrent que par leurs trimestres.
 * <ul>
 *   <li>Virement de crédit : entre deux lignes différentes (autre direction, autre compte ou autre activité).</li>
 *   <li>Réaffectation trimestrielle : entre deux trimestres différents d'une même ligne.</li>
 * </ul>
 */
public final class AmenagementRegles {

    private AmenagementRegles() {
    }

    public static void verifierVirementCredit(LigneBudgetaire source, LigneBudgetaire cible) {
        if (memeLigne(source, cible)) {
            throw new BusinessException(ErrorMessages.VIREMENT_MEME_LIGNE);
        }
        refuserCibleCloturee(cible, ErrorMessages.VIREMENT_TRIMESTRE_CLOTURE);
    }

    public static void verifierReaffectation(LigneBudgetaire source, LigneBudgetaire cible) {
        if (!memeLigne(source, cible)) {
            throw new BusinessException(ErrorMessages.REAFFECTATION_LIGNES_DIFFERENTES);
        }
        if (trimestres(source).equals(trimestres(cible))) {
            throw new BusinessException(ErrorMessages.REAFFECTATION_MEMES_TRIMESTRES);
        }
        refuserCibleCloturee(cible, ErrorMessages.REAFFECTATION_TRIMESTRE_CLOTURE);
    }

    /** La ligne cible est créditée : elle ne peut pas porter un trimestre clôturé, où plus rien ne se liquide. */
    private static void refuserCibleCloturee(LigneBudgetaire cible, String message) {
        cible.getTrimestres().stream()
                .filter(t -> t.getStatut() == TrimestreStatut.CLOTURE)
                .findFirst()
                .ifPresent(t -> {
                    throw new BusinessException(String.format(message, t.getLibelle()));
                });
    }

    static boolean memeLigne(LigneBudgetaire a, LigneBudgetaire b) {
        return Objects.equals(publicId(a.getNomenclature()), publicId(b.getNomenclature()))
                && Objects.equals(publicId(a.getDirection()), publicId(b.getDirection()))
                && activite(a).equals(activite(b));
    }

    private static String publicId(BaseEntity entity) {
        return entity != null ? entity.getPublicId() : null;
    }

    /** Insensible à la casse et aux espaces superflus : « Logiciel  SODIGER » = « logiciel sodiger ». */
    private static String activite(LigneBudgetaire ligne) {
        String nom = ligne.getNomActivite();
        return nom == null ? "" : nom.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static Set<String> trimestres(LigneBudgetaire ligne) {
        return ligne.getTrimestres().stream().map(Trimestre::getPublicId).collect(Collectors.toSet());
    }
}
