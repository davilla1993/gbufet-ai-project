package com.dgtcp.gbufet_backend.iam.service;

import com.dgtcp.gbufet_backend.auth.twofa.service.EmailDeliveryException;
import com.dgtcp.gbufet_backend.auth.twofa.service.EmailService;
import com.dgtcp.gbufet_backend.auth.twofa.service.EmailTemplateService;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;

/**
 * Remet le mot de passe provisoire à l'agent lui-même, par email : l'administrateur ne le voit jamais.
 * Un échec d'envoi lève une {@link BusinessException} : la création ou la réinitialisation est annulée.
 */
@Component
public class TemporaryPasswordMailer {

    private static final Logger log = LoggerFactory.getLogger(TemporaryPasswordMailer.class);
    private static final String TEMPLATE = "temp-password-email.html";

    private final EmailService emailService;
    private final EmailTemplateService templateService;
    private final String appUrl;

    public TemporaryPasswordMailer(EmailService emailService, EmailTemplateService templateService,
                                   @Value("${app.email.app-url}") String appUrl) {
        this.emailService = emailService;
        this.templateService = templateService;
        this.appUrl = appUrl;
    }

    public void sendNewAccount(User user, String temporaryPassword) {
        send(user, temporaryPassword, "Votre compte SYGEFE",
                "Un compte SYGEFE vient d'être créé pour vous. Voici vos identifiants de première connexion.");
    }

    public void sendReset(User user, String temporaryPassword) {
        send(user, temporaryPassword, "Réinitialisation de votre mot de passe SYGEFE",
                "Votre mot de passe SYGEFE a été réinitialisé par l'administrateur. Voici votre mot de passe provisoire.");
    }

    private void send(User user, String temporaryPassword, String subject, String intro) {
        try {
            String body = templateService.render(TEMPLATE, Map.of(
                    "firstName", user.getFirstName(),
                    "intro",     intro,
                    "username",  user.getUsername(),
                    "password",  temporaryPassword,
                    "appUrl",    appUrl));
            emailService.sendHtml(user.getEmail(), subject, body);
        } catch (IOException e) {
            log.error("Erreur de rendu du gabarit {} : {}", TEMPLATE, e.getMessage());
            throw new BusinessException(ErrorMessages.TEMP_PASSWORD_EMAIL_FAILED);
        } catch (EmailDeliveryException e) {
            throw new BusinessException(ErrorMessages.TEMP_PASSWORD_EMAIL_FAILED);
        }
    }
}
