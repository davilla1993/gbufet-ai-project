package com.dgtcp.gbufet_backend.shared.stockage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Stockage des fichiers ({@code app.stockage.*}).
 *
 * @param repertoire répertoire racine de l'adaptateur disque ; en production, un volume persistant
 */
@ConfigurationProperties(prefix = "app.stockage")
public record StockageProperties(
        @DefaultValue("pieces") String repertoire
) {
}
