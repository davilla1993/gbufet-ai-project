package com.dgtcp.gbufet_backend.auth.validation;

import com.dgtcp.gbufet_backend.auth.dto.SetPasswordDTO;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StrongPasswordTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private Set<ConstraintViolation<SetPasswordDTO>> validate(String password) {
        SetPasswordDTO dto = new SetPasswordDTO();
        dto.setNewPassword(password);
        return validator.validate(dto);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Abcdef1!", "Togo@2026", "Él3ve#Lomé"})
    void motsDePasseConformes(String password) {
        assertTrue(validate(password).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "Abcde1!",      // 7 caractères
            "abcdef1!",     // sans majuscule
            "ABCDEF1!",     // sans minuscule
            "Abcdefg!",     // sans chiffre
            "Abcdefg1",     // sans caractère spécial
            "        "      // blanc
    })
    void motsDePasseRefuses(String password) {
        assertEquals(1, validate(password).size());
    }

    @Test
    void longueurMaximaleBornee() {
        String max = "Aa1!" + "x".repeat(PasswordPolicy.MAX_LENGTH - 4);
        assertTrue(validate(max).isEmpty());
        assertEquals(1, validate(max + "x").size());
    }

    @Test
    void uneSeuleViolationAvecMessageMetier() {
        assertEquals(ErrorMessages.PASSWORD_INVALID, validate("court").iterator().next().getMessage());
    }
}
