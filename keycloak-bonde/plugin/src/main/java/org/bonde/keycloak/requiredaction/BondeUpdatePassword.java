package org.bonde.keycloak.requiredaction;

import org.keycloak.authentication.RequiredActionContext;
import org.keycloak.authentication.RequiredActionProvider;
import org.keycloak.authentication.requiredactions.UpdatePassword;
import org.keycloak.models.KeycloakSession;
import org.keycloak.sessions.AuthenticationSessionModel;

// Mesmo id da ação original e ordem maior: substitui a do Keycloak sem configuração no painel.
public class BondeUpdatePassword extends UpdatePassword {

    private static final String PASSWORD_SAVED_NOTE = "bonde-password-saved";

    @Override
    public void processAction(RequiredActionContext context) {
        AuthenticationSessionModel authSession = context.getAuthenticationSession();
        String userId = context.getUser().getId();

        if (userId.equals(authSession.getAuthNote(PASSWORD_SAVED_NOTE))) {
            authSession.removeAuthNote(PASSWORD_SAVED_NOTE);
            context.success();
            return;
        }

        super.processAction(context);

        boolean appInitiated = getId().equals(authSession.getClientNote("kc_action"));
        if (context.getStatus() != RequiredActionContext.Status.SUCCESS || appInitiated) {
            return;
        }

        // A senha já foi salva: se a pessoa fechar a aba agora, não deve ser cobrada de novo.
        authSession.removeRequiredAction(getId());
        context.getUser().removeRequiredAction(getId());
        authSession.setAuthNote(PASSWORD_SAVED_NOTE, userId);
        context.challenge(context.form().createForm("login-password-updated.ftl"));
    }

    @Override
    public RequiredActionProvider create(KeycloakSession session) {
        return new BondeUpdatePassword();
    }

    @Override
    public int order() {
        return 1;
    }
}
