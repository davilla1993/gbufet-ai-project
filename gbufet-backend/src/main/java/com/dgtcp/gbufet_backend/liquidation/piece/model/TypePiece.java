package com.dgtcp.gbufet_backend.liquidation.piece.model;

import com.dgtcp.gbufet_backend.liquidation.model.Liquidation;

import java.util.function.Function;

/**
 * Pièce justificative d'une liquidation : un numéro (porté par la liquidation) et au plus un fichier.
 * Une pièce qui a un fichier a toujours son numéro.
 */
public enum TypePiece {
    BON_COMMANDE("Bon de commande", Liquidation::getNumeroBonCommande),
    BON_LIVRAISON("Bon de livraison", Liquidation::getNumeroBonLivraison),
    FACTURE("Facture", Liquidation::getNumeroFacture),
    AUTRE("Autre pièce", Liquidation::getAutrePiece);

    private final String libelle;
    private final Function<Liquidation, String> numero;

    TypePiece(String libelle, Function<Liquidation, String> numero) {
        this.libelle = libelle;
        this.numero = numero;
    }

    public String getLibelle() {
        return libelle;
    }

    /** Vrai si la liquidation porte un numéro non vide pour cette pièce. */
    public boolean aUnNumero(Liquidation liquidation) {
        String valeur = numero.apply(liquidation);
        return valeur != null && !valeur.isBlank();
    }
}
