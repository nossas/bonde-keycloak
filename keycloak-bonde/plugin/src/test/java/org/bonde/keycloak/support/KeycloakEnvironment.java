package org.bonde.keycloak.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keycloak e MailHog descartáveis, com o JAR e o tema deste repositório.
 * O realm é criado pela API de administração e não usa dados reais.
 */
public final class KeycloakEnvironment implements AutoCloseable {

    public static final String REALM = "bonde-test";
    public static final String CLIENT_ID = "test-app";
    public static final String REDIRECT_URI = "http://localhost/callback";
    public static final int RESEND_COOLDOWN_SECONDS = 8;

    private static final ObjectMapper JSON = new ObjectMapper();

    private final HttpClient http = HttpClient.newHttpClient();
    private final Network network = Network.newNetwork();

    private final GenericContainer<?> mailhog = new GenericContainer<>("mailhog/mailhog:latest")
            .withNetwork(network)
            .withNetworkAliases("mailhog")
            .withExposedPorts(1025, 8025);

    private final GenericContainer<?> keycloak = new GenericContainer<>("quay.io/keycloak/keycloak:26.5.2")
            .withNetwork(network)
            .withExposedPorts(8080)
            .withEnv("KC_BOOTSTRAP_ADMIN_USERNAME", "admin")
            .withEnv("KC_BOOTSTRAP_ADMIN_PASSWORD", "admin")
            .withCopyFileToContainer(MountableFile.forHostPath(Path.of(System.getProperty("bonde.plugin.jar"))),
                    "/opt/keycloak/providers/keycloak-bonde-plugin.jar")
            .withCopyFileToContainer(MountableFile.forHostPath(Path.of(System.getProperty("bonde.theme.dir"))),
                    "/opt/keycloak/themes/bonde")
            .withCommand("start-dev")
            .waitingFor(Wait.forHttp("/realms/master").forPort(8080).withStartupTimeout(Duration.ofMinutes(4)));

    private String adminToken;

    public void start() throws Exception {
        mailhog.start();
        keycloak.start();
        adminToken = requestAdminToken();
        createRealm();
    }

    @Override
    public void close() {
        keycloak.stop();
        mailhog.stop();
        network.close();
    }

    public String baseUrl() {
        return "http://" + keycloak.getHost() + ":" + keycloak.getMappedPort(8080);
    }

    public String loginUrl() {
        return baseUrl() + "/realms/" + REALM + "/protocol/openid-connect/auth?client_id=" + CLIENT_ID
                + "&response_type=code&scope=openid&redirect_uri=" + encode(REDIRECT_URI);
    }

    public void createUser(String email, String password, boolean enabled) throws Exception {
        admin("POST", "/" + REALM + "/users", Map.of(
                "username", email,
                "email", email,
                "firstName", "Pessoa",
                "lastName", "Teste",
                "enabled", enabled,
                "emailVerified", true,
                "credentials", List.of(Map.of("type", "password", "value", password, "temporary", false))));
    }

    public void registerRequiredAction(String providerId) throws Exception {
        admin("POST", "/" + REALM + "/authentication/register-required-action",
                Map.of("providerId", providerId, "name", providerId));
    }

    /** Convite do administrador: e-mail com um link para as ações obrigatórias. */
    public void sendInvite(String email, List<String> actions) throws Exception {
        String users = "/" + REALM + "/users";
        String id = JSON.readTree(admin("GET", users + "?exact=true&username=" + encode(email), null))
                .get(0).path("id").asText();
        admin("PUT", users + "/" + id + "/execute-actions-email?client_id=" + CLIENT_ID
                + "&redirect_uri=" + encode(REDIRECT_URI), actions);
    }

    /** Links de ação (convite ou redefinição) enviados ao endereço, do mais antigo para o mais novo. */
    public List<String> actionLinksSentTo(String email) throws Exception {
        JsonNode items = JSON.readTree(send(HttpRequest.newBuilder(
                URI.create(mailUrl() + "/api/v2/search?kind=to&query=" + encode(email) + "&limit=50")).build()).body())
                .path("items");
        List<String> links = new ArrayList<>();
        for (int i = items.size() - 1; i >= 0; i--) {
            StringBuilder body = new StringBuilder();
            for (JsonNode part : items.get(i).path("MIME").path("Parts")) {
                body.append(decodeQuotedPrintable(part.path("Body").asText()));
            }
            Matcher link = Pattern.compile("href=\"(http[^\"]*action-token[^\"]*)\"").matcher(body);
            if (!link.find()) {
                throw new AssertionError("e-mail sem link de ação");
            }
            links.add(link.group(1).replace("&amp;", "&"));
        }
        return links;
    }

    /** O envio é assíncrono do ponto de vista do MailHog: espera um pouco antes de contar. */
    public int countMailsTo(String email) throws Exception {
        Thread.sleep(1000);
        return actionLinksSentTo(email).size();
    }

    private String mailUrl() {
        return "http://" + mailhog.getHost() + ":" + mailhog.getMappedPort(8025);
    }

    private void createRealm() throws Exception {
        admin("POST", "", Map.of(
                "realm", REALM,
                "enabled", true,
                "sslRequired", "none",
                "loginTheme", "bonde",
                "emailTheme", "bonde",
                "resetPasswordAllowed", true,
                "internationalizationEnabled", true,
                "supportedLocales", List.of("pt-BR"),
                "defaultLocale", "pt-BR",
                "smtpServer", Map.of("host", "mailhog", "port", "1025", "from", "noreply@bonde.test")));
        admin("POST", "/" + REALM + "/clients", Map.of(
                "clientId", CLIENT_ID,
                "publicClient", true,
                "redirectUris", List.of(REDIRECT_URI)));
        createLoginFlow();
        createResetFlow();
    }

    /** Login em duas etapas (e-mail e depois senha), como em produção. */
    private void createLoginFlow() throws Exception {
        String flow = "bonde-browser";
        admin("POST", "/" + REALM + "/authentication/flows",
                Map.of("alias", flow, "providerId", "basic-flow", "topLevel", true, "builtIn", false));
        addExecution(flow, "auth-username-form");
        addExecution(flow, "auth-password-form");
        admin("PUT", "/" + REALM, Map.of("browserFlow", flow));
    }

    private void createResetFlow() throws Exception {
        String flow = "bonde-reset";
        admin("POST", "/" + REALM + "/authentication/flows",
                Map.of("alias", flow, "providerId", "basic-flow", "topLevel", true, "builtIn", false));
        addExecution(flow, "bonde-reset-choose-user");
        String emailStep = addExecution(flow, "bonde-reset-credential-email");
        addExecution(flow, "reset-password");
        admin("POST", "/" + REALM + "/authentication/executions/" + emailStep + "/config", Map.of(
                "alias", "bonde-reset-email",
                "config", Map.of("resendCooldownSeconds", String.valueOf(RESEND_COOLDOWN_SECONDS))));
        admin("PUT", "/" + REALM, Map.of("resetCredentialsFlow", flow));
    }

    /** Acrescenta um passo obrigatório ao final do fluxo e devolve o id dele. */
    private String addExecution(String flow, String provider) throws Exception {
        String executions = "/" + REALM + "/authentication/flows/" + flow + "/executions";
        admin("POST", executions + "/execution", Map.of("provider", provider));
        for (JsonNode execution : JSON.readTree(admin("GET", executions, null))) {
            if (provider.equals(execution.path("providerId").asText())) {
                String id = execution.path("id").asText();
                admin("PUT", executions, Map.of("id", id, "requirement", "REQUIRED"));
                return id;
            }
        }
        throw new AssertionError("passo não encontrado no fluxo: " + provider);
    }

    private String requestAdminToken() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create(baseUrl() + "/realms/master/protocol/openid-connect/token"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "client_id=admin-cli&username=admin&password=admin&grant_type=password"))
                .build();
        return JSON.readTree(send(request).body()).path("access_token").asText();
    }

    private String admin(String method, String path, Object body) throws Exception {
        // O token do administrador dura pouco: renova a cada chamada de preparação.
        adminToken = requestAdminToken();
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl() + "/admin/realms" + path))
                .header("Authorization", "Bearer " + adminToken)
                .header("Content-Type", "application/json")
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
                .build();
        return send(request).body();
    }

    private HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 300) {
            throw new AssertionError(request.method() + " " + request.uri().getPath() + ": HTTP "
                    + response.statusCode() + " " + response.body());
        }
        return response;
    }

    private static String decodeQuotedPrintable(String text) {
        String joined = text.replaceAll("=\\r?\\n", "");
        return Pattern.compile("=([0-9A-F]{2})").matcher(joined)
                .replaceAll(m -> Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(m.group(1), 16))));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
