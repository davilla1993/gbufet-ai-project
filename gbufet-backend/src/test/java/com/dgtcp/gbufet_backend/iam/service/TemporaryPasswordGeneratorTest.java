package com.dgtcp.gbufet_backend.iam.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemporaryPasswordGeneratorTest {

    private final TemporaryPasswordGenerator generator = new TemporaryPasswordGenerator();

    @Test
    void huitCaracteresSansCaracteresAmbigus() {
        for (int i = 0; i < 500; i++) {
            String password = generator.generate();
            assertEquals(8, password.length());
            assertTrue(password.matches("[A-Za-z2-9]+"), password);
            assertTrue(password.chars().noneMatch(c -> "0O1lI".indexOf(c) >= 0), password);
        }
    }
}
