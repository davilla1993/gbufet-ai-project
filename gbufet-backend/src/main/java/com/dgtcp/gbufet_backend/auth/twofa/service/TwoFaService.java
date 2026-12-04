package com.dgtcp.gbufet_backend.auth.twofa.service;

import com.dgtcp.gbufet_backend.audit.model.AuditLog;
import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.auth.twofa.config.OtpProperties;
import com.dgtcp.gbufet_backend.auth.twofa.dto.MfaRequiredDTO;
import com.dgtcp.gbufet_backend.auth.twofa.store.OtpRenewal;
import com.dgtcp.gbufet_backend.auth.twofa.store.OtpStore;
import com.dgtcp.gbufet_backend.auth.twofa.store.OtpVerification;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TwoFaService {

    private static final Logger log        = LoggerFactory.getLogger(TwoFaService.class);
    private static final String CONFIG_KEY = "twofa.enabled";

    private final AppConfigService     appConfigService;
    private final OtpStore             otpStore;
    private final EmailTemplateService emailTemplateService;
    private final EmailService         emailService;
    private final UserRepository       userRepository;
    private final OtpProperties        otpProperties;
    private final AuditService         auditService;

    public boolean isEnabled() {
        return appConfigService.getBoolean(CONFIG_KEY, false);
    }

    /** Bascule tracée au journal d'audit (auteur, ancien et nouvel état), dans la même transaction. */
    @Transactional
    public void setEnabled(boolean enabled) {
        boolean previous = isEnabled();
        appConfigService.setBoolean(CONFIG_KEY, enabled);
        auditService.logAction("UPDATE_2FA", "CONFIG", CONFIG_KEY,
                "2FA " + (previous ? "activée" : "désactivée") + " -> " + (enabled ? "activée" : "désactivée"),
                AuditLog.ActionStatus.SUCCESS);
    }

    public MfaRequiredDTO initiateVerification(User user) {
        OtpStore.OtpCreation otp = otpStore.create(user.getUsername());
        sendOtpEmail(user, otp.code());
        return MfaRequiredDTO.builder()
                .tempToken(otp.tempToken())
                .maskedEmail(maskEmail(user.getEmail()))
                .ttlMinutes(otpProperties.ttlMinutes())
                .resendCooldownSeconds(otpProperties.resendCooldownSeconds())
                .build();
    }

    public void resend(String tempToken) {
        OtpRenewal renewal = otpStore.renew(tempToken);
        if (!renewal.renewed()) throw OtpFailures.toException(renewal);
        User user = userRepository.findByUsername(renewal.username())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.USER_NOT_FOUND));
        sendOtpEmail(user, renewal.code());
    }

    public OtpVerification verify(String tempToken, String code) {
        return otpStore.verify(tempToken, code);
    }

    public void closeSessionsOf(String username) {
        otpStore.closeSessionsOf(username);
    }

    public void sendOtpEmail(User user, String code) {
        try {
            String body = emailTemplateService.render("otp-email.html", Map.of(
                    "firstName",     user.getFirstName(),
                    "code",          code,
                    "expiryMinutes", String.valueOf(otpProperties.ttlMinutes())
            ));
            emailService.sendHtml(user.getEmail(), "Votre code de connexion SYGEFE", body);
        } catch (IOException e) {
            log.error("Erreur de rendu du template OTP: {}", e.getMessage());
            throw new BusinessException(ErrorMessages.OTP_EMAIL_FAILED);
        } catch (EmailDeliveryException e) {
            throw new BusinessException(ErrorMessages.OTP_EMAIL_FAILED);
        }
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) return email;
        return email.charAt(0) + "***" + email.substring(at);
    }
}