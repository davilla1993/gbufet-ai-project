package com.dgtcp.gbufet_backend.shared.util;

import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Validation explicite de chaque élément d'un lot reçu en corps de requête : ne dépend pas du
 * déclenchement de la validation de méthode de Spring sur {@code List<@Valid ...>}.
 */
@Component
@RequiredArgsConstructor
public class ValidationLot {

    private final Validator validator;

    public <T> void verifier(List<T> elements) {
        if (elements == null) {
            return;
        }
        Limites.assertLotValide(elements);
        for (int i = 0; i < elements.size(); i++) {
            T element = elements.get(i);
            if (element == null) {
                throw new BusinessException(ErrorMessages.VALIDATION_FAILED + " [" + i + "] : " + ErrorMessages.EMPTY_FIELD);
            }
            Set<ConstraintViolation<T>> violations = validator.validate(element);
            if (!violations.isEmpty()) {
                final int index = i;
                String detail = violations.stream()
                        .map(v -> "[" + index + "]." + v.getPropertyPath() + " : " + v.getMessage())
                        .sorted()
                        .collect(Collectors.joining(" ; "));
                throw new BusinessException(ErrorMessages.VALIDATION_FAILED + " " + detail);
            }
        }
    }
}
