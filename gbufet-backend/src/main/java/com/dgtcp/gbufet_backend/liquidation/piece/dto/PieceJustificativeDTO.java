package com.dgtcp.gbufet_backend.liquidation.piece.dto;

import com.dgtcp.gbufet_backend.liquidation.piece.model.PieceJustificative;
import com.dgtcp.gbufet_backend.liquidation.piece.model.TypePiece;

import java.time.LocalDateTime;

/** Pièce justificative telle que vue par l'écran : métadonnées seules, jamais la clé de stockage. */
public record PieceJustificativeDTO(
        String publicId,
        TypePiece typePiece,
        String typeLibelle,
        String nomFichier,
        String typeMime,
        long taille,
        String ajouteePar,
        LocalDateTime ajouteeLe
) {
    public static PieceJustificativeDTO de(PieceJustificative piece) {
        return new PieceJustificativeDTO(
                piece.getPublicId(),
                piece.getTypePiece(),
                piece.getTypePiece().getLibelle(),
                piece.getNomFichier(),
                piece.getFormat().getTypeMime(),
                piece.getTaille(),
                piece.getCreatedBy(),
                piece.getCreatedAt());
    }
}
