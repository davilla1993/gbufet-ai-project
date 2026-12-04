package com.dgtcp.gbufet_backend.shared.workflow;

import com.dgtcp.gbufet_backend.audit.service.RefusAuditRecorder;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Applique {@link WorkflowTransitions#check} et trace au journal d'audit les transitions refusées
 * (absentes du circuit, ou non permises à l'utilisateur), avec le dossier concerné.
 */
@Component
@RequiredArgsConstructor
public class TransitionAuditor {

    private final RefusAuditRecorder refusAuditRecorder;

    public void verifier(WorkflowTransitions transitions, String entityType, String entityId,
                         String from, String to, String motif) {
        try {
            transitions.check(from, to, motif);
        } catch (TransitionInterditeException | TransitionNonHabiliteeException e) {
            refusAuditRecorder.transitionRefusee(entityType, entityId, from, to);
            throw e;
        }
    }
}
