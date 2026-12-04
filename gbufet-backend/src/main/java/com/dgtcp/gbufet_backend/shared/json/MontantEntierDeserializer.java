package com.dgtcp.gbufet_backend.shared.json;

import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

import java.math.BigDecimal;

/**
 * Montant en FCFA transporté par un {@code Long} : un nombre JSON décimal (ex. 1000.9) est refusé
 * au lieu d'être tronqué en silence. Les entiers et les écritures sans partie fractionnaire (1000.0) passent.
 */
public class MontantEntierDeserializer extends ValueDeserializer<Long> {

    @Override
    public Long deserialize(JsonParser p, DeserializationContext ctxt) {
        if (p.currentToken() == JsonToken.VALUE_NUMBER_FLOAT) {
            BigDecimal valeur = p.getDecimalValue();
            if (valeur.stripTrailingZeros().scale() > 0) {
                throw new BusinessException(ErrorMessages.MONTANT_ENTIER_REQUIS);
            }
            try {
                return valeur.longValueExact();
            } catch (ArithmeticException e) {
                throw new BusinessException(ErrorMessages.MONTANT_ENTIER_REQUIS);
            }
        }
        return p.getLongValue();
    }
}
