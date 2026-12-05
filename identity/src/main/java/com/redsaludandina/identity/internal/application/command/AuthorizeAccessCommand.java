package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.shared.application.cqrs.Command;

/**
 * Comando interno de Identidad: «este usuario quiere acceder a este recurso». Si la política lo niega,
 * el intento queda en el outbox y el comando falla con
 * {@link com.redsaludandina.shared.application.ForbiddenAccessException}.
 *
 * <p>Otro servicio no llama este comando. Llama {@code POST /api/access-checks}, que corre aquí en su
 * propia transacción: la negación queda confirmada aunque el caso de uso que pidió el acceso falle.
 */
public record AuthorizeAccessCommand(String userId, String resource, String patientId, String centerId,
                                     String specialty) implements Command {
}
