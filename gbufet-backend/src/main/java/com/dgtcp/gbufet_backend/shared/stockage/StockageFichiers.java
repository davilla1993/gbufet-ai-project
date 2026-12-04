package com.dgtcp.gbufet_backend.shared.stockage;

import java.io.InputStream;

/**
 * Port de stockage des fichiers (pièces justificatives…).
 *
 * <p>Le code métier ne connaît que cette interface ; un adaptateur décide où et comment les octets
 * sont rangés (disque local aujourd'hui, stockage objet demain) sans que le métier change.
 *
 * <p>Une <b>clé</b> est opaque : produite par l'adaptateur, elle ne contient jamais de donnée fournie
 * par l'utilisateur (nom de fichier compris), ce qui ferme la porte aux chemins piégés.
 */
public interface StockageFichiers {

    /**
     * Enregistre le contenu et renvoie sa clé. Le flux est lu jusqu'au bout ; l'appelant le ferme.
     *
     * @throws StockageException si le contenu n'a pas pu être enregistré (rien n'est conservé)
     */
    String enregistrer(InputStream contenu);

    /**
     * Ouvre le contenu en lecture. L'appelant ferme le flux.
     *
     * @throws StockageException si la clé est inconnue ou le support illisible
     */
    InputStream ouvrir(String cle);

    /** Supprime le contenu. Sans effet si la clé n'existe plus ; ne lève pas d'exception. */
    void supprimer(String cle);
}
