package com.dgtcp.gbufet_backend.audit.model;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_user_name", columnList = "username"),
        @Index(name = "idx_action_date", columnList = "actionDate"),
        @Index(name = "idx_entity_type", columnList = "entityType"),
        @Index(name = "idx_action_status", columnList = "status")
})

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog extends BaseEntity {

    @Column(name = "username", length = 255)
    private String username;

    /** Profil (rôle) actif de l'auteur au moment de l'action ; null pour une action sans utilisateur authentifié. */
    @Column(name = "profil_actif", length = 50)
    private String profilActif;

    @Column(nullable = false, length = 100)
    private String action;

    @Column(nullable = false, length = 50)
    private String entityType;

    @Column(length = 100)
    private String entityId;

    @Column(columnDefinition = "TEXT")
    private String details;

    @Column(length = 50)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(nullable = false)
    private LocalDateTime actionDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ActionStatus status;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    public enum ActionStatus {
        SUCCESS,
        FAILED
    }
}


