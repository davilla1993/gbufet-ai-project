package com.dgtcp.gbufet_backend.audit.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Trace en FAILED les refus d'accès (403) et les transitions de circuit refusées. L'écriture est
 * indépendante de la transaction de la requête (annulée par l'exception) et ne change jamais la
 * réponse : une erreur d'écriture est seulement loguée. Textes bornés, sans corps ni paramètre.
 */
@Component
@RequiredArgsConstructor
public class RefusAuditRecorder {

    private static final Logger log = LoggerFactory.getLogger(RefusAuditRecorder.class);

    public static final String ACTION_ACCES_REFUSE = "ACCESS_DENIED";
    public static final String ACTION_TRANSITION_REFUSEE = "TRANSITION_DENIED";
    public static final String ACTION_PROPRE_DOSSIER_REFUSE = "PROPRE_DOSSIER_DENIED";
    public static final String ACTION_GARDE_FOU_REFUSE = "IAM_SAFEGUARD_DENIED";
    private static final String ENTITE_SECURITE = "SECURITE";
    private static final int MAX_MOTIF = 300;
    private static final int MAX_CHEMIN = 200;
    private static final int MAX_STATUT = 20;
    private static final int MAX_ID = 100;

    private final AuditService auditService;

    /** 403 d'un utilisateur authentifié ; les requêtes anonymes (401) sont ignorées. */
    public void accesRefuse(HttpServletRequest request) {
        try {
            String username = utilisateurAuthentifie();
            if (username == null) return;
            String details = "Accès refusé : " + borner(request.getMethod(), 10)
                    + " " + borner(request.getRequestURI(), MAX_CHEMIN);
            auditService.logActionRefus(username, ACTION_ACCES_REFUSE, ENTITE_SECURITE, null,
                    details, AuditLog.ActionStatus.FAILED);
        } catch (Exception e) {
            log.error("Échec de l'écriture du refus d'accès au journal d'audit", e);
        }
    }

    public void transitionRefusee(String entityType, String entityId, String from, String to) {
        try {
            String username = utilisateurAuthentifie();
            if (username == null) return;
            String details = "Transition refusée : " + borner(from, MAX_STATUT) + " vers " + borner(to, MAX_STATUT);
            auditService.logActionRefus(username, ACTION_TRANSITION_REFUSEE, entityType,
                    borner(entityId, MAX_ID), details, AuditLog.ActionStatus.FAILED);
        } catch (Exception e) {
            log.error("Échec de l'écriture de la transition refusée au journal d'audit", e);
        }
    }

    public void propreDossierRefuse(String entityType, String entityId) {
        try {
            String username = utilisateurAuthentifie();
            if (username == null) return;
            auditService.logActionRefus(username, ACTION_PROPRE_DOSSIER_REFUSE, entityType,
                    borner(entityId, MAX_ID), "Validation de son propre dossier refusée", AuditLog.ActionStatus.FAILED);
        } catch (Exception e) {
            log.error("Échec de l'écriture du refus de propre dossier au journal d'audit", e);
        }
    }

    /** Refus d'un garde-fou de l'administration des comptes (auditeur, propre compte, familles, cumul, rôle ADMIN). */
    public void gardeFouRefuse(String entityType, String entityId, String cible, String motif) {
        try {
            String username = utilisateurAuthentifie();
            if (username == null) return;
            String details = "Refus : " + bornerTexte(motif, MAX_MOTIF)
                    + " | Cible : " + bornerTexte(cible, MAX_ID);
            auditService.logActionRefus(username, ACTION_GARDE_FOU_REFUSE, entityType,
                    borner(entityId, MAX_ID), details, AuditLog.ActionStatus.FAILED);
        } catch (Exception e) {
            log.error("Échec de l'écriture du refus de garde-fou au journal d'audit", e);
        }
    }

    /** Refus métier d'une opération (suppression, modification) : motif rédigé par l'application, texte borné. */
    public void operationRefusee(String action, String entityType, String entityId, String motif) {
        try {
            String username = utilisateurAuthentifie();
            if (username == null) return;
            auditService.logActionRefus(username, action, entityType, borner(entityId, MAX_ID),
                    "Refus : " + bornerTexte(motif, MAX_MOTIF), AuditLog.ActionStatus.FAILED);
        } catch (Exception e) {
            log.error("Échec de l'écriture du refus d'opération au journal d'audit", e);
        }
    }

    private static String utilisateurAuthentifie() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken || !auth.isAuthenticated()) return null;
        return auth.getName();
    }

    /** Valeur venant du client : jeu de caractères restreint (pas de saut de ligne), longueur plafonnée. */
    static String borner(String valeur, int max) {
        if (valeur == null) return null;
        String propre = valeur.length() > max ? valeur.substring(0, max) : valeur;
        return propre.replaceAll("[^A-Za-z0-9/_.:-]", "?");
    }

    /** Message rédigé par l'application : accents et espaces conservés, caractères de contrôle retirés, longueur plafonnée. */
    static String bornerTexte(String valeur, int max) {
        if (valeur == null) return null;
        String propre = valeur.replaceAll("\\p{Cntrl}", " ");
        return propre.length() > max ? propre.substring(0, max) : propre;
    }
}
