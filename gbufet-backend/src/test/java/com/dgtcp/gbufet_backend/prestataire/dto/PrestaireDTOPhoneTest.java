package com.dgtcp.gbufet_backend.prestataire.dto;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrestaireDTOPhoneTest {

    private static final Pattern PHONE = Pattern.compile(PrestaireDTO.PHONE_REGEX);

    @ParameterizedTest
    @ValueSource(strings = {
            // Togo
            "90010203", "90 01 02 03", "+228 90 01 02 03", "+22890010203", "+228-90-01-02-03",
            // Étranger
            "+33 6 12 34 56 78", "+33612345678", "+1-555-123-4567", "+229 97 12 34 56", "+44 20 7946 0958"
    })
    void accepteNumerosTogolaisEtEtrangers(String numero) {
        assertTrue(PHONE.matcher(numero).matches(), numero);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "9001020",             // Togo : 7 chiffres
            "900102030",           // Togo : 9 chiffres sans indicatif
            "+228 90 01 02 03 04", // +228 avec trop de chiffres
            "0033612345678",       // étranger sans « + »
            "+0 612345678",        // indicatif commençant par 0
            "+33 12345",           // trop court
            "+33 6123456789012345",// au-delà d'E.164
            "abc", ""
    })
    void refuseFormatsInvalides(String numero) {
        assertFalse(PHONE.matcher(numero).matches(), numero);
    }
}