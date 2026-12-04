package com.dgtcp.gbufet_backend.compte.dto;

import java.util.List;

/** Rejet d'opérations par le TGE : les opérations visées et le motif, dans le corps de la requête. */
public record RejetOperationsDTO(List<String> publicIds, String motif) {
}
