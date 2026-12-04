package com.dgtcp.gbufet_backend.audit.dto;

import java.util.List;

/**
 * Synthèse du journal d'audit pour le tableau de bord de l'auditeur, calculée sur
 * l'ensemble du journal (et non sur les dernières actions affichées).
 */
public record AuditStatsDTO(
        long total,
        long reussies,
        long echecs,
        /** Nombre d'actions par type d'action, du plus fréquent au moins fréquent. */
        List<Compte> parAction,
        /** Nombre d'actions par type d'entité, du plus fréquent au moins fréquent. */
        List<Compte> parEntite) {

    public record Compte(String cle, long nombre) {}
}
