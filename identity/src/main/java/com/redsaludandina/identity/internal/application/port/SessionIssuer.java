package com.redsaludandina.identity.internal.application.port;

import com.redsaludandina.identity.internal.application.query.SessionView;

/** Quien emite los tokens (puerto de lectura): no cambia nada en identity. */
public interface SessionIssuer {

    SessionView login(String userId, String password);

    SessionView refresh(String refreshToken);
}
