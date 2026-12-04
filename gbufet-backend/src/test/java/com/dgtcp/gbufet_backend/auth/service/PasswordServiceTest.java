package com.dgtcp.gbufet_backend.auth.service;

import com.dgtcp.gbufet_backend.audit.service.AuditService;
import com.dgtcp.gbufet_backend.auth.protection.AccountLockout;
import com.dgtcp.gbufet_backend.iam.model.User;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordServiceTest {

    private static final String PROVISOIRE = "Prov1soire!";
    private static final String NOUVEAU    = "Nouveau@26";

    private final UserRepository  userRepository  = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final PasswordService service =
            new PasswordService(userRepository, passwordEncoder, mock(AuditService.class), mock(AccountLockout.class));

    private User user(boolean firstLogin) {
        User user = new User();
        user.setUsername("agent");
        user.setPassword(passwordEncoder.encode(PROVISOIRE));
        user.setFirstLogin(firstLogin);
        when(userRepository.findByUsername("agent")).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void premierLoginDefinitLeMotDePasseEtLeveLObligation() {
        User user = user(true);
        service.setInitialPassword("agent", NOUVEAU);
        assertTrue(passwordEncoder.matches(NOUVEAU, user.getPassword()));
        assertFalse(user.getFirstLogin());
    }

    @Test
    void definitionRefuseeHorsPremierLogin() {
        user(false);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.setInitialPassword("agent", NOUVEAU));
        assertEquals(ErrorMessages.PASSWORD_ALREADY_SET, ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void definitionRefuseeSiIdentiqueAuProvisoire() {
        user(true);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.setInitialPassword("agent", PROVISOIRE));
        assertEquals(ErrorMessages.PASSWORD_REUSED, ex.getMessage());
    }

    @Test
    void changementExigeLeMotDePasseActuel() {
        user(false);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.changePassword("agent", "Mauvais#1", NOUVEAU));
        assertEquals(ErrorMessages.CURRENT_PASSWORD_INCORRECT, ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void changementRefuseSiIdentiqueAlActuel() {
        user(false);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.changePassword("agent", PROVISOIRE, PROVISOIRE));
        assertEquals(ErrorMessages.PASSWORD_REUSED, ex.getMessage());
    }

    @Test
    void changementAccepte() {
        User user = user(false);
        service.changePassword("agent", PROVISOIRE, NOUVEAU);
        assertTrue(passwordEncoder.matches(NOUVEAU, user.getPassword()));
    }
}
