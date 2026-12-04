package com.dgtcp.gbufet_backend.liquidation.piece.repository;

import com.dgtcp.gbufet_backend.liquidation.model.Liquidation;
import com.dgtcp.gbufet_backend.liquidation.piece.model.PieceJustificative;
import com.dgtcp.gbufet_backend.liquidation.piece.model.TypePiece;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PieceJustificativeRepository extends JpaRepository<PieceJustificative, Long> {

    List<PieceJustificative> findAllByLiquidation(Liquidation liquidation);

    Optional<PieceJustificative> findByPublicIdAndLiquidation(String publicId, Liquidation liquidation);

    Optional<PieceJustificative> findByLiquidationAndTypePiece(Liquidation liquidation, TypePiece typePiece);
}
