package com.dgtcp.gbufet_backend.nomenclature.repository;
import com.dgtcp.gbufet_backend.nomenclature.enums.NomenclatureVersionStatut;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.nomenclature.model.NomenclatureVersion;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface NomenclatureVersionRepository extends JpaRepository<NomenclatureVersion, Long> {
    Optional<NomenclatureVersion> findByPublicId(String publicId);
    Optional<NomenclatureVersion> findByStatut(NomenclatureVersionStatut statut);
    boolean existsByCode(String code);
    List<NomenclatureVersion> findAllByOrderByCreatedAtDesc();
}


