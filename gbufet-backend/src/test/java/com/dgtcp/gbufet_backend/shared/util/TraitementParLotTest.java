package com.dgtcp.gbufet_backend.shared.util;

import com.dgtcp.gbufet_backend.shared.exception.BusinessException;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TraitementParLotTest {

    @Test
    void traiteTousLesElementsDansLOrdre() {
        List<String> traites = new ArrayList<>();
        TraitementParLot.toutOuRien(List.of("A", "B", "C"), e -> e, traites::add);
        assertEquals(List.of("A", "B", "C"), traites);
    }

    @Test
    void sArreteAuPremierEchecEnNommantLElementFautif() {
        List<String> traites = new ArrayList<>();

        BusinessException e = assertThrows(BusinessException.class, () ->
                TraitementParLot.toutOuRien(List.of("A", "B", "C"), el -> "Élément " + el, el -> {
                    if (el.equals("B")) throw new BusinessException("Statut incompatible.", "CODE_X");
                    traites.add(el);
                }));

        assertEquals(List.of("A"), traites);
        assertEquals("Élément B : Statut incompatible. Aucun élément de la sélection n'a été traité.", e.getMessage());
        assertEquals("CODE_X", e.getCode());
    }

    @Test
    void lesErreursTechniquesNeSontPasMasquees() {
        assertThrows(IllegalStateException.class, () ->
                TraitementParLot.toutOuRien(List.of("A"), el -> el, el -> {
                    throw new IllegalStateException("panne");
                }));
    }
}
