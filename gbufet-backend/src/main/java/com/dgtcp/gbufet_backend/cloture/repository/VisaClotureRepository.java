package com.dgtcp.gbufet_backend.cloture.repository;

import com.dgtcp.gbufet_backend.cloture.enums.CibleCloture;
import com.dgtcp.gbufet_backend.cloture.enums.NatureVisa;
import com.dgtcp.gbufet_backend.cloture.model.VisaCloture;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VisaClotureRepository extends JpaRepository<VisaCloture, Long> {

    /** Visas de plusieurs cibles (un exercice et ses trimestres), en une requête. */
    List<VisaCloture> findByCiblePublicIdIn(java.util.Collection<String> ciblePublicIds);

    Optional<VisaCloture> findByCibleTypeAndCiblePublicIdAndNature(
            CibleCloture cibleType, String ciblePublicId, NatureVisa nature);

    boolean existsByCibleTypeAndCiblePublicIdAndNature(
            CibleCloture cibleType, String ciblePublicId, NatureVisa nature);
}
