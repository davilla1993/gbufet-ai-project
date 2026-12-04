package com.dgtcp.gbufet_backend.nomenclature.repository;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.nomenclature.model.NomenclatureVersion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NomenclatureRepository extends JpaRepository<Nomenclature, Long> {
    Optional<Nomenclature> findByPublicId(String publicId);
    List<Nomenclature> findAllByVersion(NomenclatureVersion version);
    List<Nomenclature> findAllByVersionOrderByCodeAsc(NomenclatureVersion version);
    List<Nomenclature> findAllByVersionAndNiveauOrderByCodeAsc(NomenclatureVersion version, Integer niveau);
    Optional<Nomenclature> findByCodeAndVersion(String code, NomenclatureVersion version);
    List<Nomenclature> findAllByParentOrderByCodeAsc(Nomenclature parent);
    boolean existsByParent(Nomenclature parent);
    long countByVersion(NomenclatureVersion version);
}


