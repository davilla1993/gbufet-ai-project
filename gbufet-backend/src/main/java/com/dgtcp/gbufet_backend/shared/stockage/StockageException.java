package com.dgtcp.gbufet_backend.shared.stockage;

/**
 * Panne du support de stockage (disque plein, droits, fichier disparu). Erreur technique : elle aboutit
 * à une erreur 500 avec une référence, le détail ne part que dans les journaux du serveur.
 */
public class StockageException extends RuntimeException {

    public StockageException(String message) {
        super(message);
    }

    public StockageException(String message, Throwable cause) {
        super(message, cause);
    }
}
