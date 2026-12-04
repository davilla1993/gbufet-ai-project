package com.dgtcp.gbufet_backend.cloture.dto;

import com.dgtcp.gbufet_backend.cloture.enums.NatureVisa;

import java.time.LocalDateTime;

/** Visa posé : qui, quand. {@code retirable} : l'utilisateur connecté en est l'auteur et la cible n'est pas clôturée. */
public record VisaClotureDTO(NatureVisa nature, String auteurNom, LocalDateTime date, boolean retirable) {
}
