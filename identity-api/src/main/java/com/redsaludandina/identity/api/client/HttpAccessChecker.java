package com.redsaludandina.identity.api.client;

import com.redsaludandina.shared.application.ForbiddenAccessException;
import com.redsaludandina.shared.domain.Require;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Cliente HTTP del contrato de Identidad. Una respuesta 403 se vuelve la misma excepción que ve el dominio.
 *
 * Lado cliente del contrato: llama a {@code AccessApi} (POST /api/access-checks) en el puerto 8081. La URL
 * base viene de {@code redsalud.identity.base-url} (EpisodeConfiguration / LegacyConfiguration). Si
 * identity no responde se lanza IllegalStateException: "negar por defecto", nunca se concede acceso sin una
 * decisión explícita.
 *
 * Con Cognito activo, {@code /api/access-checks} exige un JWT como el resto de la API. El cliente reenvía el
 * access token de la petición en curso ({@code bearerToken}); así identity autentica la llamada con la
 * misma identidad del usuario, sin credenciales de servicio aparte. Sin token (perfil local) el usuario va
 * en X-User-Id.
 */
public final class HttpAccessChecker implements AccessChecker {

    /** Solo lo lee el perfil local; con Cognito, identity toma el usuario del token. */
    private static final String LOCAL_USER = "X-User-Id";

    private final HttpClient client;
    private final String baseUrl;
    private final Supplier<Optional<String>> bearerToken;

    public HttpAccessChecker(String baseUrl) {
        this(baseUrl, Optional::empty);
    }

    /**
     * @param bearerToken access token de la petición en curso, si hay uno; se reenvía a identity
     */
    public HttpAccessChecker(String baseUrl, Supplier<Optional<String>> bearerToken) {
        this.baseUrl = Require.text(baseUrl, "identityBaseUrl");
        this.bearerToken = Objects.requireNonNull(bearerToken, "bearerToken");
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    }

    /**
     * 204/200 → autorizado. 403 → ForbiddenAccessException con el {@code detail} del ProblemDetail (la
     * razón de la política). Cualquier otro código → error (fail closed).
     */
    @Override
    public void check(AccessRequest request) {
        HttpResponse<String> response = send(request);
        if (response.statusCode() == 204 || response.statusCode() == 200) {
            return;
        }
        if (response.statusCode() == 403) {
            throw new ForbiddenAccessException(detailOf(response.body()));
        }
        throw new IllegalStateException("Identidad respondió " + response.statusCode());
    }

    private HttpResponse<String> send(AccessRequest request) {
        HttpRequest.Builder http = HttpRequest.newBuilder(URI.create(baseUrl + "/api/access-checks"))
                .timeout(Duration.ofSeconds(3))
                .header("Content-Type", "application/json")
                .header(LOCAL_USER, request.userId())
                .POST(HttpRequest.BodyPublishers.ofString(json(request)));
        bearerToken.get().ifPresent(token -> http.header("Authorization", "Bearer " + token));
        try {
            return client.send(http.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException error) {
            throw new IllegalStateException("No se pudo consultar identidad", error);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("No se pudo consultar identidad", error);
        }
    }

    /**
     * JSON escrito a mano para no arrastrar Jackson al contrato (el JAR queda mínimo).
     */
    private static String json(AccessRequest request) {
        return "{\"userId\":" + quoted(request.userId())
                + ",\"resource\":" + quoted(request.resource())
                + ",\"patientId\":" + quoted(request.patientId())
                + ",\"centerId\":" + quoted(request.centerId())
                + ",\"specialty\":" + nullable(request.specialty()) + "}";
    }

    private static String nullable(String value) {
        return value == null ? "null" : quoted(value);
    }

    private static String quoted(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /**
     * Extrae el campo "detail" del ProblemDetail (RFC 9457) que genera ErrorHandler en identity.
     */
    private static String detailOf(String body) {
        String mark = "\"detail\":\"";
        int start = body == null ? -1 : body.indexOf(mark);
        if (start < 0) {
            return "El acceso fue denegado";
        }
        int from = start + mark.length();
        int end = body.indexOf('"', from);
        return end < 0 ? "El acceso fue denegado" : body.substring(from, end);
    }
}
