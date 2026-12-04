package com.dgtcp.gbufet_backend.compte.repository;
import com.dgtcp.gbufet_backend.compte.model.CompteReserve;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CompteReserveRepository extends JpaRepository<CompteReserve, Long> {
    Optional<CompteReserve> findByPublicId(String publicId);
    Optional<CompteReserve> findByExercice_PublicId(String exercicePublicId);
}


