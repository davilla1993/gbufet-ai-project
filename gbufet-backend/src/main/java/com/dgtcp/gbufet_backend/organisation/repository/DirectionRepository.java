package com.dgtcp.gbufet_backend.organisation.repository;
import com.dgtcp.gbufet_backend.organisation.model.Direction;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DirectionRepository extends JpaRepository<Direction, Long> {
    Optional<Direction> findByPublicId(String publicId);
    Optional<Direction> findByCode(String code);
}


