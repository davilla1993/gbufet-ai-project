package com.dgtcp.gbufet_backend.shared.workflow;

import com.dgtcp.gbufet_backend.shared.exception.BusinessException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WorkflowTransitionsTest {

    // Même table que LiquidationService (circuit C3)
    private final WorkflowTransitions liquidation = WorkflowTransitions.builder()
            .allow("C1",  "C2",  "liquidation:submit")
            .allow("C2",  "C3A", "liquidation:validate")
            .allow("C2",  "C3B", "liquidation:validate")
            .allow("C3A", "C4A", "liquidation:approve")
            .allow("C3A", "C4B", "liquidation:approve")
            .allow("C4T", "C4A", "compte:overdraft")
            .allow("C4T", "C4R", "compte:overdraft")
            .motifRequiredFor("C3B", "C4B", "C4R")
            .build();

    private static void loginWith(String... authorities) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "user", null, Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList()));
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void cdfmPeutSoumettreMaisNiViserNiApprouver() {
        loginWith("liquidation:read", "liquidation:write", "liquidation:submit");
        assertDoesNotThrow(() -> liquidation.check("C1", "C2", null));
        assertThrows(AccessDeniedException.class, () -> liquidation.check("C2", "C3A", null));
        assertThrows(AccessDeniedException.class, () -> liquidation.check("C3A", "C4A", null));
    }

    @Test
    void odViseMaisNApprouvePas() {
        loginWith("liquidation:validate");
        assertDoesNotThrow(() -> liquidation.check("C2", "C3A", null));
        assertThrows(AccessDeniedException.class, () -> liquidation.check("C3A", "C4A", null));
        assertThrows(BusinessException.class, () -> liquidation.check("C2", "C4A", null));
    }

    @Test
    void opNePeutPasSauterLeVisaOd() {
        loginWith("liquidation:write", "liquidation:approve");
        assertDoesNotThrow(() -> liquidation.check("C3A", "C4A", null));
        assertThrows(BusinessException.class, () -> liquidation.check("C2", "C4A", null));
    }

    @Test
    void odAvecDelegationOpNePeutPlusAllerDirectementEnC4A() {
        loginWith("liquidation:validate", "liquidation:approve");
        assertThrows(BusinessException.class, () -> liquidation.check("C2", "C4A", null));
    }

    @Test
    void transitionHorsCircuitRefuseeMemePourToutesPermissions() {
        loginWith("liquidation:submit", "liquidation:validate", "liquidation:approve");
        assertThrows(BusinessException.class, () -> liquidation.check("C1", "C4A", null));
        assertThrows(BusinessException.class, () -> liquidation.check("C4A", "C1", null));
    }

    @Test
    void rejetSansMotifRefuse() {
        loginWith("liquidation:validate");
        assertThrows(BusinessException.class, () -> liquidation.check("C2", "C3B", null));
        assertThrows(BusinessException.class, () -> liquidation.check("C2", "C3B", "  "));
        assertDoesNotThrow(() -> liquidation.check("C2", "C3B", "Pièces manquantes"));
    }

    @Test
    void seulLeTgePeutTrancherUneDemandeDeDepassement() {
        loginWith("liquidation:validate", "liquidation:approve", "compte:validate");
        assertThrows(AccessDeniedException.class, () -> liquidation.check("C4T", "C4A", null));
        assertThrows(AccessDeniedException.class, () -> liquidation.check("C4T", "C4R", "Solde insuffisant"));

        loginWith("compte:read", "compte:validate", "compte:overdraft");
        assertDoesNotThrow(() -> liquidation.check("C4T", "C4A", null));
        assertThrows(AccessDeniedException.class, () -> liquidation.check("C3A", "C4A", null));
    }

    @Test
    void rejetDeDepassementSansMotifRefuseMaisVisaOdSansMotifAdmis() {
        loginWith("compte:overdraft");
        assertThrows(BusinessException.class, () -> liquidation.check("C4T", "C4R", null));
        assertThrows(BusinessException.class, () -> liquidation.check("C4T", "C4R", " "));
        assertDoesNotThrow(() -> liquidation.check("C4T", "C4R", "Approvisionnement attendu"));
        // Le rejet est définitif : plus de retour à l'approbateur
        assertThrows(BusinessException.class, () -> liquidation.check("C4T", "C3A", "Approvisionnement attendu"));

        loginWith("liquidation:validate");
        assertDoesNotThrow(() -> liquidation.check("C2", "C3A", null));
    }

    @Test
    void sansAuthentificationToutEstRefuse() {
        assertThrows(AccessDeniedException.class, () -> liquidation.check("C1", "C2", null));
    }
}
