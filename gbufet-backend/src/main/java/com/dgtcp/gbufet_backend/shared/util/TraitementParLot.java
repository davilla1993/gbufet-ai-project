package com.dgtcp.gbufet_backend.shared.util;

import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.exception.GbufetException;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Traitement d'un lot en « tout ou rien » : au premier échec, l'exception remonte et la transaction
 * de l'appelant annule tout le lot. Le message nomme l'élément fautif et rappelle que rien n'a été traité.
 */
public final class TraitementParLot {

    private TraitementParLot() {
    }

    /**
     * @param libelle désignation lisible d'un élément (référence, code…), utilisée seulement en cas d'échec
     */
    public static <T> void toutOuRien(List<T> elements, Function<T, String> libelle, Consumer<T> action) {
        Limites.assertLotValide(elements);
        for (T element : elements) {
            try {
                action.accept(element);
            } catch (GbufetException e) {
                throw new BusinessException(
                        String.format(ErrorMessages.LOT_ELEMENT_EN_ECHEC, libelle.apply(element), e.getMessage()),
                        e.getCode());
            }
        }
    }
}
