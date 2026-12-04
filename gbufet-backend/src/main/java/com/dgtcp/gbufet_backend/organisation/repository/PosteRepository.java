package com.dgtcp.gbufet_backend.organisation.repository;
import com.dgtcp.gbufet_backend.organisation.model.Poste;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PosteRepository extends JpaRepository<Poste, Long> {
    Optional<Poste> findByPublicId(String publicId);
    Optional<Poste> findByName(String name);
}


