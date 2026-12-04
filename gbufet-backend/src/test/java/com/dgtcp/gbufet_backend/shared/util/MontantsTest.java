package com.dgtcp.gbufet_backend.shared.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MontantsTest {

    private static String lisible(String s) {
        return s.replace(' ', ' ');
    }

    @Test
    void separeLesMilliers() {
        assertEquals("40 000 000", lisible(Montants.format(40_000_000)));
        assertEquals("1 500", lisible(Montants.format(1_500)));
        assertEquals("999", lisible(Montants.format(999)));
        assertEquals("0", lisible(Montants.format(0)));
    }

    @Test
    void montantNegatif() {
        assertEquals("-1 500 000", lisible(Montants.format(-1_500_000)));
    }
}
