package com.redsaludandina.identity.internal.application.query;

import com.redsaludandina.shared.application.cqrs.Query;

/** Pide otro access token sin volver a enviar la contraseña. */
public record RefreshSessionQuery(String refreshToken) implements Query<SessionView> {
}
