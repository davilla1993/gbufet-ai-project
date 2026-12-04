package com.dgtcp.gbufet_backend.shared.dto;

/** Corps d'une requête portant un motif (rejet) : hors de l'URL, donc hors des journaux d'accès. */
public record MotifDTO(String motif) {
}
