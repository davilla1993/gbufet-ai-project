package com.dgtcp.gbufet_backend.prestataire.repository;
import com.dgtcp.gbufet_backend.prestataire.model.Prestataire;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface PrestaireRepository extends JpaRepository<Prestataire, Long> {
    Optional<Prestataire> findByPublicId(String publicId);
    Optional<Prestataire> findByPublicIdAndDeletedFalse(String publicId);
    Page<Prestataire> findAllByDeletedFalse(Pageable pageable);

    /** Prestataires proposables sur un nouveau dossier : actifs et non supprimés, triés par nom d'affichage. */
    @Query("SELECT p FROM Prestataire p WHERE p.deleted = false AND p.active = true "
            + "ORDER BY LOWER(COALESCE(p.denominationSociale, p.nom, '')), LOWER(COALESCE(p.prenom, ''))")
    List<Prestataire> findActifs();
    Optional<Prestataire> findByIdentifiantFiscal(String identifiantFiscal);
}


