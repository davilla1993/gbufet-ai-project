package com.dgtcp.gbufet_backend.audit.service;
import com.dgtcp.gbufet_backend.audit.dto.AuditLogDTO;
import com.dgtcp.gbufet_backend.audit.dto.AuditStatsDTO;
import com.dgtcp.gbufet_backend.audit.mapper.AuditLogMapper;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.repository.AuditLogRepository;
import com.dgtcp.gbufet_backend.auth.security.AppUserDetails;
import com.dgtcp.gbufet_backend.shared.util.LikeEscaper;

import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final AuditLogMapper auditLogMapper;

    // ── Écriture ──────────────────────────────────────────────────────────────
    /** Action de l'utilisateur connecté (ou SYSTEM hors requête). */
    @Transactional(propagation = Propagation.REQUIRED)
    public void logAction(String action, String entityType, String entityId,
                          String details, AuditLog.ActionStatus status) {
        logActionAs(currentUsername(), action, entityType, entityId, details, status);
    }

    /**
     * Action attribuée à un utilisateur nommé explicitement : événements de connexion, qui ont
     * lieu avant que l'utilisateur soit authentifié (sinon enregistrés sous « anonymousUser »).
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void logActionAs(String username, String action, String entityType, String entityId,
                            String details, AuditLog.ActionStatus status) {
        logActionAs(username, action, entityType, entityId, details, status, activeProfileOf(username));
    }

    /**
     * Variante où le profil actif est connu de l'appelant : à la connexion, l'utilisateur n'est
     * pas encore authentifié dans le contexte de sécurité, mais le profil qu'on lui ouvre est connu.
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void logActionAs(String username, String action, String entityType, String entityId,
                            String details, AuditLog.ActionStatus status, String profilActif) {
        AuditLog log = AuditLog.builder()
                .username(username)
                .profilActif(profilActif)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .details(details)
                .actionDate(LocalDateTime.now())
                .status(status)
                .ipAddress(extractClientIp())
                .build();

        auditLogRepository.save(log);
    }

    /**
     * Refus tracé dans sa propre transaction : l'entrée survit à l'annulation de la transaction de la
     * requête (exception levée). À appeler depuis un autre bean pour que le proxy s'applique.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logActionRefus(String username, String action, String entityType, String entityId,
                               String details, AuditLog.ActionStatus status) {
        AuditLog log = AuditLog.builder()
                .username(username)
                .profilActif(activeProfileOf(username))
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .details(details)
                .actionDate(LocalDateTime.now())
                .status(status)
                .ipAddress(extractClientIp())
                .build();

        auditLogRepository.save(log);
    }

    /** Profil actif du contexte de sécurité, seulement s'il est celui de l'utilisateur nommé ; null sinon. */
    private static String activeProfileOf(String username) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails user
                && user.getUsername().equals(username)) {
            return user.getActiveRoleName();
        }
        return null;
    }

    private static String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return "SYSTEM";
        if (auth instanceof AnonymousAuthenticationToken) return "ANONYME";
        return auth.getName();
    }

    /**
     * Jamais lue dans les en-têtes : le client les écrit librement. Derrière un reverse-proxy de
     * confiance, Tomcat a déjà substitué l'adresse réelle (voir {@code server.tomcat.remoteip}).
     */
    private String extractClientIp() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            HttpServletRequest request = attrs.getRequest();
            return request.getRemoteAddr();
        } catch (Exception e) {
            return null;
        }
    }

    // ── Lecture / Recherche ───────────────────────────────────────────────────
    /** Synthèse de tout le journal (tableau de bord de l'auditeur), calculée par la base. */
    @Transactional(readOnly = true)
    public AuditStatsDTO getStats() {
        return new AuditStatsDTO(
                auditLogRepository.count(),
                auditLogRepository.countByStatus(AuditLog.ActionStatus.SUCCESS),
                auditLogRepository.countByStatus(AuditLog.ActionStatus.FAILED),
                auditLogRepository.compterParAction(),
                auditLogRepository.compterParEntite());
    }

    @Transactional(readOnly = true)
    public Page<AuditLogDTO> getAuditLogs(
            LocalDateTime dateDebut,
            LocalDateTime dateFin,
            AuditLog.ActionStatus status,
            String entityType,
            String action,
            String username,
            Pageable pageable) {

        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (dateDebut != null)
                predicates.add(cb.greaterThanOrEqualTo(root.get("actionDate"), dateDebut));
            if (dateFin != null)
                predicates.add(cb.lessThanOrEqualTo(root.get("actionDate"), dateFin));
            if (status != null)
                predicates.add(cb.equal(root.get("status"), status));
            if (entityType != null && !entityType.isBlank())
                predicates.add(cb.equal(root.get("entityType"), entityType));
            if (action != null && !action.isBlank())
                predicates.add(cb.equal(root.get("action"), action));
            if (username != null && !username.isBlank())
                predicates.add(cb.like(cb.lower(root.get("username")),
                        LikeEscaper.contains(username), LikeEscaper.ESCAPE));

            query.orderBy(cb.desc(root.get("actionDate")));
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return auditLogMapper.toDtoPage(auditLogRepository.findAll(spec, pageable));
    }
}


