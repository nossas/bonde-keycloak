package org.bonde.keycloak.invite;

import org.bonde.keycloak.support.Browser;
import org.bonde.keycloak.support.Browser.Page;
import org.bonde.keycloak.support.KeycloakEnvironment;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InviteLinkIT {

    private static final KeycloakEnvironment keycloak = new KeycloakEnvironment();

    @BeforeAll
    static void start() throws Exception {
        keycloak.start();
        keycloak.registerRequiredAction("UPDATE_PROFILE_FIELDS");
        keycloak.registerRequiredAction("UPDATE_INTEREST_FIELDS");
    }

    @AfterAll
    static void stop() {
        keycloak.close();
    }

    @Test
    void inviteLinkGoesStraightToTheFirstAction() throws Exception {
        String email = "convite@bonde.test";
        keycloak.createUser(email, "SenhaAntiga!1", true);
        keycloak.sendInvite(email, List.of("UPDATE_PASSWORD", "UPDATE_PROFILE_FIELDS", "UPDATE_INTEREST_FIELDS"));

        Browser browser = new Browser();
        Page redirect = browser.open(keycloak.actionLinksSentTo(email).get(0));

        assertAll(
                () -> assertEquals("info", redirect.name()),
                // Este navegador de teste não executa JavaScript: confere se a tela manda seguir sozinha.
                () -> assertTrue(redirect.html().contains("window.location.replace"), "sem redirecionamento"),
                () -> assertFalse(redirect.visibleText().contains("requiredAction."), "nomes técnicos na tela"));
        assertEquals("login-update-password", browser.open(redirect.link("login-actions/action-token")).name());
    }
}
