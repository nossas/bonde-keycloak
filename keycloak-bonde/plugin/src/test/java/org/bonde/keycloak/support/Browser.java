package org.bonde.keycloak.support;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Navegador mínimo: guarda cookies, segue redirecionamentos e envia formulários. */
public class Browser {

    private final HttpClient http = HttpClient.newHttpClient();
    private final Map<String, String> cookies = new LinkedHashMap<>();

    public Page open(String url) throws Exception {
        return request(URI.create(url), null);
    }

    public Page submit(String url, Map<String, String> form) throws Exception {
        return request(URI.create(url), form);
    }

    private Page request(URI uri, Map<String, String> form) throws Exception {
        for (int redirects = 0; redirects < 10; redirects++) {
            HttpRequest.Builder request = HttpRequest.newBuilder(uri);
            if (!cookies.isEmpty()) {
                request.header("Cookie", cookies.entrySet().stream()
                        .map(c -> c.getKey() + "=" + c.getValue())
                        .collect(Collectors.joining("; ")));
            }
            if (form != null) {
                request.header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(form.entrySet().stream()
                                .map(f -> encode(f.getKey()) + "=" + encode(f.getValue()))
                                .collect(Collectors.joining("&"))));
            }
            HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            for (String header : response.headers().allValues("set-cookie")) {
                String pair = header.split(";", 2)[0];
                int separator = pair.indexOf('=');
                cookies.put(pair.substring(0, separator), pair.substring(separator + 1));
            }
            String location = response.headers().firstValue("location").orElse(null);
            if (location == null) {
                return new Page(uri.toString(), response.statusCode(), response.body());
            }
            uri = uri.resolve(location);
            form = null;
            if (uri.toString().startsWith(KeycloakEnvironment.REDIRECT_URI)) {
                return new Page(uri.toString(), response.statusCode(), "");
            }
        }
        throw new AssertionError("redirecionamentos demais");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    public record Page(String url, int status, String html) {

        /** Nome da tela, como o tema informa em data-page-id; "app" depois de entrar. */
        public String name() {
            if (url.startsWith(KeycloakEnvironment.REDIRECT_URI)) {
                return "app";
            }
            Matcher id = Pattern.compile("data-page-id=\"login-([^\"]+)\"").matcher(html);
            return id.find() ? id.group(1) : "HTTP " + status;
        }

        public String formAction() {
            return find("<form[^>]*?action=\"([^\"]+)\"");
        }

        public String link(String containing) {
            String href = find("href=\"([^\"]*" + Pattern.quote(containing) + "[^\"]*)\"");
            return URI.create(url).resolve(href).toString();
        }

        /** Só o texto que a pessoa vê. */
        public String visibleText() {
            return html.replaceAll("(?s)<(script|style|head)\\b.*?</\\1>", " ")
                    .replaceAll("<[^>]+>", " ")
                    .replaceAll("\\s+", " ")
                    .trim();
        }

        private String find(String regex) {
            Matcher match = Pattern.compile(regex, Pattern.DOTALL).matcher(html);
            if (!match.find()) {
                throw new AssertionError("não encontrado na tela " + name() + ": " + regex);
            }
            return match.group(1).replace("&amp;", "&");
        }
    }
}
