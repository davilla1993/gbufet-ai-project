package com.dgtcp.gbufet_backend.liquidation.piece.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

/**
 * Limites des pièces justificatives ({@code app.pieces.*}).
 *
 * @param tailleMax taille maximale d'un fichier
 */
@ConfigurationProperties(prefix = "app.pieces")
public record PiecesProperties(
        @DefaultValue("5MB") DataSize tailleMax
) {
}
