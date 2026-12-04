package com.redsaludandina.shared.event;

import com.redsaludandina.shared.domain.DomainEvent;
import com.redsaludandina.shared.domain.Require;
import java.time.Instant;

/**
 * La política de acceso negó a un usuario un recurso clínico; la auditoría guarda el intento.
 *
 * Publica: identity (AuthorizeAccessHandler, en su propia transacción antes de responder 403). Consume:
 * insights → AuditConsumer → AccessLogWriter (tabla append-only o S3 Object Lock). ADR-004.
 */
public record AccessDenied(
        String userId,
        String resource,
        String reason,
        Instant occurredAt) implements DomainEvent {

    public AccessDenied {
        userId = Require.text(userId, "userId");
        resource = Require.text(resource, "resource");
        reason = Require.text(reason, "reason");
        Require.notNull(occurredAt, "occurredAt");
    }
}
