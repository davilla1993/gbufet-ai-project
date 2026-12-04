package com.dgtcp.gbufet_backend.audit.repository;
import com.dgtcp.gbufet_backend.audit.dto.AuditStatsDTO;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long>,
        JpaSpecificationExecutor<AuditLog> {

    long countByStatus(AuditLog.ActionStatus status);

    @Query("SELECT new com.dgtcp.gbufet_backend.audit.dto.AuditStatsDTO$Compte(a.action, COUNT(a))"
            + " FROM AuditLog a GROUP BY a.action ORDER BY COUNT(a) DESC")
    List<AuditStatsDTO.Compte> compterParAction();

    @Query("SELECT new com.dgtcp.gbufet_backend.audit.dto.AuditStatsDTO$Compte(a.entityType, COUNT(a))"
            + " FROM AuditLog a GROUP BY a.entityType ORDER BY COUNT(a) DESC")
    List<AuditStatsDTO.Compte> compterParEntite();
}
