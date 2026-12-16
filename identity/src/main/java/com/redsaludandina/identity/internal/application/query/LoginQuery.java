package com.redsaludandina.identity.internal.application.query;

import com.redsaludandina.shared.application.cqrs.Query;

/**
 * Pide una sesión. Es una consulta porque no cambia nada en identity.
 *
 * @param user correo de la cuenta o id de un usuario creado por el aprovisionador (med-1)
 */
public record LoginQuery(String user, String password) implements Query<SessionView> {
}
