package com.dgtcp.gbufet_backend.iam.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Mot de passe provisoire remis par l'admin lors d'une réinitialisation, à recopier au clavier :
 * caractères ambigus exclus (0/O, 1/l/I). Il doit être remplacé au premier login.
 */
@Component
public class TemporaryPasswordGenerator {

    private static final int    LENGTH   = 8;
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    private final SecureRandom random = new SecureRandom();

    public String generate() {
        StringBuilder sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
