package com.dgtcp.gbufet_backend.audit.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogDTO {
    private String publicId;
    private String username;
    private String userFullName;
    private String userRole;
    /** Profil actif de l'auteur au moment de l'action (null si aucun utilisateur authentifié). */
    private String profilActif;
    private String action;
    private String entityType;
    private String entityId;
    private String details;
    private String ipAddress;
    private LocalDateTime actionDate;
    private String status;
    private String errorMessage;
}

