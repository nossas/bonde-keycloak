package org.bonde.keycloak.resetpassword;

import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.authenticators.broker.AbstractIdpAuthenticator;
import org.keycloak.authentication.authenticators.browser.AbstractUsernameFormAuthenticator;
import org.keycloak.authentication.authenticators.resetcred.ResetCredentialChooseUser;
import org.keycloak.events.Details;
import org.keycloak.models.DefaultActionTokenKey;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.KeycloakModelUtils;
import org.keycloak.sessions.AuthenticationSessionModel;

public class BondeResetCredentialChooseUser extends ResetCredentialChooseUser {

    public static final String PROVIDER_ID = "bonde-reset-choose-user";

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        AuthenticationSessionModel authSession = context.getAuthenticationSession();
        String attempted = authSession.getAuthNote(AbstractUsernameFormAuthenticator.ATTEMPTED_USERNAME);

        boolean handledByKeycloak = authSession.getAuthNote(AbstractIdpAuthenticator.EXISTING_USER_INFO) != null
                || authSession.getAuthNote(DefaultActionTokenKey.ACTION_TOKEN_USER_ID) != null;

        if (handledByKeycloak || attempted == null || attempted.isBlank()) {
            super.authenticate(context);
            return;
        }

        String username = attempted.trim();
        context.getEvent().detail(Details.USERNAME, username);

        // A próxima tela é igual com ou sem usuário, para não revelar quais contas existem.
        UserModel user = KeycloakModelUtils.findUserByNameOrEmail(context.getSession(), context.getRealm(), username);
        if (user != null && user.isEnabled()) {
            context.setUser(user);
        }
        context.success();
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "BONDE - Reset: usar e-mail já informado";
    }

    @Override
    public String getHelpText() {
        return "Usa o e-mail informado no login; só pede o e-mail se ele não for conhecido.";
    }
}
