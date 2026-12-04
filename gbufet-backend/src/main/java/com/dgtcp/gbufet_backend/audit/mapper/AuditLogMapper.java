package com.dgtcp.gbufet_backend.audit.mapper;
import com.dgtcp.gbufet_backend.audit.dto.AuditLogDTO;
import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AuditLogMapper {

    private final UserRepository userRepository;

    /**
     * Les auteurs de la page sont lus en une seule requête : une lecture par entrée rendait l'export et
     * l'impression du journal complet très lents (plusieurs minutes pour 1 500 entrées).
     */
    public Page<AuditLogDTO> toDtoPage(Page<AuditLog> logs) {
        var usernames = logs.getContent().stream()
                .map(AuditLog::getUsername)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, User> auteurs = usernames.isEmpty() ? Map.of()
                : userRepository.findByUsernameIn(usernames).stream()
                        .collect(Collectors.toMap(User::getUsername, Function.identity(), (a, b) -> a));
        return logs.map(log -> toDto(log, auteurs.get(log.getUsername())));
    }

    /** {@code user} : l'auteur de l'entrée, ou null s'il n'existe plus (ou « inconnu »). */
    public AuditLogDTO toDto(AuditLog log, User user) {
        String fullName = user != null ? user.getFirstName() + " " + user.getLastName() : log.getUsername();
        String roleName = user != null ? user.getRole().getDescription() : "N/A";

        return AuditLogDTO.builder()
                .publicId(log.getPublicId())
                .username(log.getUsername())
                .userFullName(fullName)
                .userRole(roleName)
                .profilActif(log.getProfilActif())
                .action(log.getAction())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .details(log.getDetails())
                .ipAddress(log.getIpAddress())
                .actionDate(log.getActionDate())
                .status(log.getStatus() != null ? log.getStatus().name() : null)
                .errorMessage(log.getErrorMessage())
                .build();
    }
}
