package com.redsaludandina.identity.api;

import com.redsaludandina.identity.api.client.AccessRequest;
import com.redsaludandina.identity.internal.application.command.AuthorizeAccessCommand;
import com.redsaludandina.identity.internal.application.command.AuthorizeAccessHandler;
import com.redsaludandina.shared.application.ForbiddenAccessException;
import com.redsaludandina.shared.infrastructure.web.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de Identidad. Responde 204 si la política autoriza y 403 si la niega, con el intento ya registrado.
 *
 * Capa API (adaptador de entrada). Solo traduce HTTP → comando: la decisión vive en la aplicación
 * (AuthorizeAccessHandler), no en el controlador (ADR-004). Flujo:
 *
 * AccessRequest (identity-api) → AuthorizeAccessCommand → AuthorizeAccessHandler → AccessPolicy →
 * User/Role. Si niega: AccessDenied al outbox + ForbiddenAccessException → ErrorHandler → 403.
 */
@RestController
public class AccessApi {

    private final AuthorizeAccessHandler authorize;

    public AccessApi(AuthorizeAccessHandler authorize) {
        this.authorize = authorize;
    }

    /**
     * Cada quien pregunta solo por sí mismo: preguntar por otro revelaría sus relaciones de atención y dejaría
     * denegaciones a su nombre en la auditoría.
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/api/access-checks")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void check(@RequestBody AccessRequest request, @AuthenticatedUser String userId) {
        if (!userId.equals(request.userId())) {
            throw new ForbiddenAccessException("Solo se puede consultar el acceso propio");
        }
        authorize.handle(new AuthorizeAccessCommand(request.userId(), request.resource(), request.patientId(),
                request.centerId(), request.specialty()));
    }
}
