package com.dgtcp.gbufet_backend.budget.repository;
import com.dgtcp.gbufet_backend.budget.model.BudgetStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BudgetStatusRepository extends JpaRepository<BudgetStatus, Long> {
    Optional<BudgetStatus> findByCode(String code);
    Optional<BudgetStatus> findByPublicId(String publicId);
}


