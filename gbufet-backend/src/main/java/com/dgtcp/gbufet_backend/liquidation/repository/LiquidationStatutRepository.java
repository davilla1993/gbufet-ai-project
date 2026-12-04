package com.dgtcp.gbufet_backend.liquidation.repository;
import com.dgtcp.gbufet_backend.liquidation.model.Liquidation;
import com.dgtcp.gbufet_backend.liquidation.model.LiquidationStatut;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LiquidationStatutRepository extends JpaRepository<LiquidationStatut, Long> {
    Optional<LiquidationStatut> findByCode(String code);
}


