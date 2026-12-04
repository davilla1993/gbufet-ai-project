package com.dgtcp.gbufet_backend.shared.workflow;

import com.dgtcp.gbufet_backend.audit.service.RefusAuditRecorder;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Applique {@link PropreDossier#assertPasCreateur} et trace au journal d'audit (FAILED, hors de la
 * transaction annulée) la tentative de valider ou d'approuver son propre dossier.
 */
@Component
@RequiredArgsConstructor
public class PropreDossierAuditor {

    private final RefusAuditRecorder refusAuditRecorder;

    public void verifier(BaseEntity entite, String entityType, String entityId, String message, String dossier) {
        try {
            PropreDossier.assertPasCreateur(entite, message, dossier);
        } catch (BusinessException e) {
            refusAuditRecorder.propreDossierRefuse(entityType, entityId);
            throw e;
        }
    }
}
