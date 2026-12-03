package org.bonde.keycloak.resetpassword;

import jakarta.ws.rs.core.Response;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.actiontoken.resetcred.ResetCredentialsActionToken;
import org.keycloak.authentication.authenticators.browser.AbstractUsernameFormAuthenticator;
import org.keycloak.authentication.authenticators.resetcred.ResetCredentialEmail;
import org.keycloak.common.util.Time;
import org.keycloak.email.EmailException;
import org.keycloak.email.EmailTemplateProvider;
import org.keycloak.events.Details;
import org.keycloak.events.Errors;
import org.keycloak.events.EventBuilder;
import org.keycloak.events.EventType;
import org.keycloak.models.AuthenticatorConfigModel;
import org.keycloak.models.DefaultActionTokenKey;
import org.keycloak.models.UserModel;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.services.ServicesLogger;
import org.keycloak.services.messages.Messages;
import org.keycloak.sessions.AuthenticationSessionCompoundId;
import org.keycloak.sessions.AuthenticationSessionModel;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

// SEGURANÇA: nenhum caminho pode chamar success() sem openedEmailLink(),
// porque o botão de reenvio posta para a mesma URL de ação.
public class BondeResetCredentialEmail extends ResetCredentialEmail {

    public static final String PROVIDER_ID = "bonde-reset-credential-email";

    private static final String COOLDOWN_CONFIG = "resendCooldownSeconds";
    private static final int DEFAULT_COOLDOWN_SECONDS = 60;
    private static final String LAST_SENT_NOTE = "bonde-reset-email-last-sent";
    private static final String RESEND_PARAM = "resend";

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        if (openedEmailLink(context)) {
            super.authenticate(context);
            return;
        }
        sendAndShowPage(context);
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        if (openedEmailLink(context)) {
            super.action(context);
            return;
        }
        if (context.getHttpRequest().getDecodedFormParameters().containsKey(RESEND_PARAM)) {
            sendAndShowPage(context);
        } else {
            showPage(context);
        }
    }

    // O Keycloak só grava essa nota depois de validar o token do link enviado por e-mail.
    private boolean openedEmailLink(AuthenticationFlowContext context) {
        UserModel user = context.getUser();
        return user != null && user.getId().equals(
                context.getAuthenticationSession().getAuthNote(DefaultActionTokenKey.ACTION_TOKEN_USER_ID));
    }

    private void sendAndShowPage(AuthenticationFlowContext context) {
        if (remainingSeconds(context) == 0) {
            context.getAuthenticationSession().setAuthNote(LAST_SENT_NOTE, String.valueOf(Time.currentTime()));
            if (!sendEmail(context)) {
                return;
            }
        }
        showPage(context);
    }

    private boolean sendEmail(AuthenticationFlowContext context) {
        UserModel user = context.getUser();
        AuthenticationSessionModel authSession = context.getAuthenticationSession();
        String username = authSession.getAuthNote(AbstractUsernameFormAuthenticator.ATTEMPTED_USERNAME);
        EventBuilder event = context.getEvent();

        if (user == null) {
            return true;
        }
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            event.clone().user(user).detail(Details.USERNAME, username).error(Errors.INVALID_EMAIL);
            return true;
        }

        // Limite por conta: vale mesmo que a pessoa reinicie o login ou use outro navegador.
        String key = PROVIDER_ID + ":" + context.getRealm().getId() + ":" + user.getId();
        if (!context.getSession().singleUseObjects().putIfAbsent(key, cooldownSeconds(context))) {
            return true;
        }

        int validity = context.getRealm().getActionTokenGeneratedByUserLifespan(ResetCredentialsActionToken.TOKEN_TYPE);
        ResetCredentialsActionToken token = new ResetCredentialsActionToken(user.getId(), user.getEmail(),
                Time.currentTime() + validity,
                AuthenticationSessionCompoundId.fromAuthSession(authSession).getEncodedId(),
                authSession.getClient().getClientId());
        String link = context.getActionTokenUrl(
                token.serialize(context.getSession(), context.getRealm(), context.getUriInfo())).toString();

        try {
            context.getSession().getProvider(EmailTemplateProvider.class)
                    .setRealm(context.getRealm())
                    .setUser(user)
                    .setAuthenticationSession(authSession)
                    .sendPasswordReset(link, TimeUnit.SECONDS.toMinutes(validity));
            event.clone().event(EventType.SEND_RESET_PASSWORD)
                    .user(user)
                    .detail(Details.USERNAME, username)
                    .detail(Details.EMAIL, user.getEmail())
                    .detail(Details.CODE_ID, authSession.getParentSession().getId())
                    .success();
            return true;
        } catch (EmailException e) {
            event.clone().event(EventType.SEND_RESET_PASSWORD)
                    .detail(Details.USERNAME, username)
                    .user(user)
                    .error(Errors.EMAIL_SEND_FAILED);
            ServicesLogger.LOGGER.failedToSendPwdResetEmail(e);
            Response error = context.form()
                    .setError(Messages.EMAIL_SENT_ERROR)
                    .createErrorPage(Response.Status.INTERNAL_SERVER_ERROR);
            context.failure(AuthenticationFlowError.INTERNAL_ERROR, error);
            return false;
        }
    }

    private void showPage(AuthenticationFlowContext context) {
        String attempted = context.getAuthenticationSession()
                .getAuthNote(AbstractUsernameFormAuthenticator.ATTEMPTED_USERNAME);
        // Mostra apenas o que a pessoa digitou, nunca o e-mail cadastrado na conta.
        String sentTo = attempted != null && attempted.contains("@") ? attempted : "";

        context.challenge(context.form()
                .setAttribute("bondeSentTo", sentTo)
                .setAttribute("bondeResendWait", remainingSeconds(context))
                .createForm("login-reset-email-sent.ftl"));
    }

    private int remainingSeconds(AuthenticationFlowContext context) {
        String lastSent = context.getAuthenticationSession().getAuthNote(LAST_SENT_NOTE);
        if (lastSent == null) {
            return 0;
        }
        return Math.max(0, Integer.parseInt(lastSent) + cooldownSeconds(context) - Time.currentTime());
    }

    private int cooldownSeconds(AuthenticationFlowContext context) {
        AuthenticatorConfigModel config = context.getAuthenticatorConfig();
        String value = config == null || config.getConfig() == null ? null : config.getConfig().get(COOLDOWN_CONFIG);
        try {
            return value == null ? DEFAULT_COOLDOWN_SECONDS : Math.max(1, Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            return DEFAULT_COOLDOWN_SECONDS;
        }
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "BONDE - Reset: enviar e-mail e mostrar \"Verifique seu email\"";
    }

    @Override
    public String getHelpText() {
        return "Envia o link de redefinição e permite reenviar depois de um intervalo.";
    }

    @Override
    public boolean isConfigurable() {
        return true;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        List<ProviderConfigProperty> inherited = super.getConfigProperties();
        List<ProviderConfigProperty> properties = inherited == null ? new ArrayList<>() : new ArrayList<>(inherited);
        properties.add(new ProviderConfigProperty(COOLDOWN_CONFIG, "Intervalo para reenvio (segundos)",
                "Tempo mínimo entre dois envios do link.", ProviderConfigProperty.STRING_TYPE,
                String.valueOf(DEFAULT_COOLDOWN_SECONDS)));
        return properties;
    }
}
