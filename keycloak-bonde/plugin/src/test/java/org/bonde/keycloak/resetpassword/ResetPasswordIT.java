package org.bonde.keycloak.resetpassword;

import org.bonde.keycloak.support.Browser;
import org.bonde.keycloak.support.Browser.Page;
import org.bonde.keycloak.support.KeycloakEnvironment;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResetPasswordIT {

    private static final String OLD_PASSWORD = "SenhaAntiga!1";
    private static final String NEW_PASSWORD = "SenhaNova!2";
    private static final String FORGED_PASSWORD = "SenhaForjada!3";
    private static final String SENT_PAGE = "login-reset-email-sent";

    private static final KeycloakEnvironment keycloak = new KeycloakEnvironment();

    @BeforeAll
    static void start() throws Exception {
        keycloak.start();
    }

    @AfterAll
    static void stop() {
        keycloak.close();
    }

    @Test
    void passwordOnlyChangesAfterOpeningTheEmailLink() throws Exception {
        String email = "link@bonde.test";
        keycloak.createUser(email, OLD_PASSWORD, true);
        Browser browser = new Browser();
        Page sent = forgotPassword(browser, email);
        assertEquals(SENT_PAGE, sent.name());
        String actionUrl = sent.formAction();

        assertForgedRequestsGoNowhere(browser, actionUrl);

        waitForCooldown();
        assertEquals(SENT_PAGE, browser.submit(actionUrl, Map.of("resend", "true")).name());
        assertEquals(2, keycloak.countMailsTo(email), "o reenvio deveria mandar um novo e-mail");
        assertForgedRequestsGoNowhere(browser, actionUrl);

        assertEquals("app", logIn(email, OLD_PASSWORD).name(), "a senha antiga continua valendo");
        assertNotEquals("app", logIn(email, FORGED_PASSWORD).name(), "a senha forjada não pode valer");

        Page newPassword = browser.open(keycloak.actionLinksSentTo(email).get(1));
        assertEquals("login-update-password", newPassword.name());
        Page updated = browser.submit(newPassword.formAction(),
                Map.of("password-new", NEW_PASSWORD, "password-confirm", NEW_PASSWORD));
        assertEquals("login-password-updated", updated.name());
        assertEquals("app", browser.submit(updated.formAction(), Map.of()).name());

        assertEquals("app", logIn(email, NEW_PASSWORD).name());
        assertNotEquals("app", logIn(email, OLD_PASSWORD).name());
    }

    @Test
    void sameScreenWithOrWithoutAnAccount() throws Exception {
        String existing = "existe@bonde.test";
        String missing = "naoexiste@bonde.test";
        String disabled = "desativada@bonde.test";
        keycloak.createUser(existing, OLD_PASSWORD, true);
        keycloak.createUser(disabled, OLD_PASSWORD, false);

        // Abre "Esqueceu sua senha?" direto, sem passar pela etapa de e-mail do login.
        Page withAccount = forgotPasswordDirectly(new Browser(), existing);
        Page withoutAccount = forgotPasswordDirectly(new Browser(), missing);
        Page disabledAccount = forgotPasswordDirectly(new Browser(), disabled);

        String expected = withAccount.visibleText().replace(existing, "EMAIL");
        assertAll(
                () -> assertEquals(SENT_PAGE, withAccount.name()),
                () -> assertEquals(SENT_PAGE, withoutAccount.name()),
                () -> assertEquals(SENT_PAGE, disabledAccount.name()),
                () -> assertEquals(withAccount.status(), withoutAccount.status()),
                () -> assertEquals(withAccount.status(), disabledAccount.status()),
                () -> assertEquals(expected, withoutAccount.visibleText().replace(missing, "EMAIL")),
                () -> assertEquals(expected, disabledAccount.visibleText().replace(disabled, "EMAIL")));
        assertEquals(1, keycloak.countMailsTo(existing));
        assertEquals(0, keycloak.countMailsTo(missing));
        assertEquals(0, keycloak.countMailsTo(disabled));
    }

    @Test
    void resendIsLimitedOnTheServer() throws Exception {
        String email = "limite@bonde.test";
        keycloak.createUser(email, OLD_PASSWORD, true);
        Browser browser = new Browser();
        Page sent = forgotPassword(browser, email);
        int wait = resendWait(sent);
        assertTrue(wait > 0 && wait <= KeycloakEnvironment.RESEND_COOLDOWN_SECONDS, "contador: " + wait);

        // O botão fica desativado na tela, mas o servidor também precisa recusar.
        for (int i = 0; i < 3; i++) {
            browser.submit(sent.formAction(), Map.of("resend", "true"));
        }
        assertEquals(1, keycloak.countMailsTo(email), "reenvio antes do intervalo");

        // O limite é por conta: começar de novo em outro navegador não contorna.
        assertEquals(SENT_PAGE, forgotPassword(new Browser(), email).name());
        assertEquals(1, keycloak.countMailsTo(email), "outro navegador, mesma conta");

        waitForCooldown();
        browser.submit(sent.formAction(), Map.of("resend", "true"));
        assertEquals(2, keycloak.countMailsTo(email), "reenvio depois do intervalo");
    }

    private void assertForgedRequestsGoNowhere(Browser browser, String actionUrl) throws Exception {
        for (Map<String, String> form : List.of(
                Map.<String, String>of(),
                Map.of("resend", "true"),
                Map.of("password-new", FORGED_PASSWORD, "password-confirm", FORGED_PASSWORD))) {
            assertEquals(SENT_PAGE, browser.submit(actionUrl, form).name(), "POST " + form.keySet());
        }
        String afterGet = browser.open(actionUrl).name();
        assertTrue(!afterGet.equals("login-update-password") && !afterGet.equals("app"), "GET levou a: " + afterGet);
    }

    /** Informa o e-mail no login e clica em "Esqueceu sua senha?" na tela de senha. */
    private Page forgotPassword(Browser browser, String email) throws Exception {
        Page username = browser.open(keycloak.loginUrl());
        Page password = browser.submit(username.formAction(), Map.of("username", email));
        return browser.open(password.link("reset-credentials"));
    }

    private Page forgotPasswordDirectly(Browser browser, String email) throws Exception {
        Page login = browser.open(keycloak.loginUrl());
        String tabId = queryParam(login.formAction(), "tab_id");
        Page form = browser.open(keycloak.baseUrl() + "/realms/" + KeycloakEnvironment.REALM
                + "/login-actions/reset-credentials?client_id=" + KeycloakEnvironment.CLIENT_ID + "&tab_id=" + tabId);
        return browser.submit(form.formAction(), Map.of("username", email));
    }

    private Page logIn(String email, String password) throws Exception {
        Browser browser = new Browser();
        Page username = browser.open(keycloak.loginUrl());
        Page passwordPage = browser.submit(username.formAction(), Map.of("username", email));
        return browser.submit(passwordPage.formAction(), Map.of("password", password));
    }

    private static void waitForCooldown() throws InterruptedException {
        Thread.sleep((KeycloakEnvironment.RESEND_COOLDOWN_SECONDS + 1) * 1000L);
    }

    private static int resendWait(Page page) {
        Matcher wait = Pattern.compile("data-wait=\"(\\d+)\"").matcher(page.html());
        assertTrue(wait.find(), "tela sem contador");
        return Integer.parseInt(wait.group(1));
    }

    private static String queryParam(String url, String name) {
        for (String pair : URI.create(url).getRawQuery().split("&")) {
            if (pair.startsWith(name + "=")) {
                return pair.substring(name.length() + 1);
            }
        }
        throw new AssertionError("parâmetro ausente: " + name);
    }
}
