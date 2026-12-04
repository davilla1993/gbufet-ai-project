package com.dgtcp.gbufet_backend.cloture.dto;

/**
 * Dossiers encore en cours sur un trimestre ou un exercice : tant qu'il en reste, ni visa ni clôture.
 * Les opérations du compte ne concernent que l'exercice (0 pour un trimestre).
 *
 * @param lignes        lignes budgétaires en D1, D2 ou D3A (les brouillons D0 ne bloquent pas)
 * @param liquidations  liquidations en C1, C2 ou C3A
 * @param depassements  liquidations en C4T (dépassement en attente de l'autorisation du TGE)
 * @param amenagements  aménagements en attente de l'OD
 * @param operations    opérations du compte en FR1 ou FR2
 */
public record DossiersEnCours(long lignes, long liquidations, long depassements, long amenagements, long operations) {

    /** Périmètre du visa « budget » (CDFM) : lignes, liquidations (dépassements compris) et aménagements. */
    public long budget() {
        return lignes + liquidations + depassements + amenagements;
    }

    /** Périmètre du visa « compte » (TGE) : opérations du compte et dépassements en attente. */
    public long compte() {
        return operations + depassements;
    }

    public long total() {
        return lignes + liquidations + depassements + amenagements + operations;
    }

    public boolean aucun() {
        return total() == 0;
    }

    /** « 2 ligne(s) budgétaire(s), 1 liquidation(s) » : seuls les nombres non nuls sont cités. */
    public String decrire() {
        java.util.List<String> parts = new java.util.ArrayList<>();
        if (lignes > 0) parts.add(lignes + " ligne(s) budgétaire(s)");
        if (liquidations > 0) parts.add(liquidations + " liquidation(s)");
        if (depassements > 0) parts.add(depassements + " dépassement(s) en attente du TGE");
        if (amenagements > 0) parts.add(amenagements + " aménagement(s)");
        if (operations > 0) parts.add(operations + " opération(s) du compte");
        return String.join(", ", parts);
    }
}
