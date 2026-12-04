package com.redsaludandina.shared.infrastructure.messaging;

import com.redsaludandina.shared.application.messaging.OutboxMessage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Publica un evento del outbox en los servicios suscritos. Un fallo deja el mensaje para el próximo relevo.
 *
 * Destinos: EventRoutes. Receptor: EventInboxController del otro servicio. Timeouts cortos (2 s de
 * conexión, 3 s de respuesta) para que un suscriptor caído no frene el relevo.
 */
public final class RemoteEventPublisher {

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final EventSerializer serializer;
    private final EventRoutes routes;

    public RemoteEventPublisher(EventSerializer serializer, EventRoutes routes) {
        this.serializer = serializer;
        this.routes = routes;
    }

    /**
     * Hace POST /api/events a cada URL configurada para el tipo del evento. Sin rutas, no hace nada.
     */
    public void publish(OutboxMessage message) {
        String targets = routes.getRemote().getOrDefault(message.type(), "");
        if (targets.isBlank()) {
            return;
        }
        for (String target : targets.split(",")) {
            post(target.strip(), message);
        }
    }

    private void post(String baseUrl, OutboxMessage message) {
        if (baseUrl.isEmpty()) {
            return;
        }
        send(request(baseUrl, message));
    }

    private HttpRequest request(String baseUrl, OutboxMessage message) {
        return HttpRequest.newBuilder(URI.create(baseUrl + "/api/events"))
                .timeout(Duration.ofSeconds(3))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body(message)))
                .build();
    }

    /**
     * Construye a mano el JSON de EventNotice; el payload (JSON del evento) viaja como string escapado.
     */
    private String body(OutboxMessage message) {
        return "{\"eventId\":\"" + message.eventId() + "\",\"type\":" + quoted(message.type())
                + ",\"payload\":" + quoted(serializer.toJson(message.event())) + "}";
    }

    private static String quoted(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private void send(HttpRequest request) {
        HttpResponse<String> response = call(request);
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("El suscriptor respondió " + response.statusCode());
        }
    }

    private HttpResponse<String> call(HttpRequest request) {
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException error) {
            throw new IllegalStateException("No se pudo entregar el evento", error);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("No se pudo entregar el evento", error);
        }
    }
}
