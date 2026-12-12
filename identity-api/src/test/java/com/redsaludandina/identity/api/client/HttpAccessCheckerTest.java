package com.redsaludandina.identity.api.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * El cliente reenvía el access token del usuario a identity y no inventa encabezados sin token.
 */
class HttpAccessCheckerTest {

    private static final AccessRequest REQUEST = new AccessRequest("med-1", "EPISODE", "pac-1", "centro-a", null);

    private final AtomicReference<String> receivedAuthorization = new AtomicReference<>();
    private HttpServer identity;

    @BeforeEach
    void startIdentity() throws IOException {
        identity = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        identity.createContext("/api/access-checks", exchange -> {
            receivedAuthorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        identity.start();
    }

    @AfterEach
    void stopIdentity() {
        identity.stop(0);
    }

    @Test
    void theCallersTokenIsForwarded() {
        new HttpAccessChecker(baseUrl(), () -> Optional.of("token-del-usuario")).check(REQUEST);

        assertThat(receivedAuthorization.get()).isEqualTo("Bearer token-del-usuario");
    }

    @Test
    void withoutATokenNoAuthorizationHeaderIsSent() {
        new HttpAccessChecker(baseUrl()).check(REQUEST);

        assertThat(receivedAuthorization.get()).isNull();
    }

    private String baseUrl() {
        return "http://127.0.0.1:" + identity.getAddress().getPort();
    }
}
