package com.redsaludandina.identity.internal.application.query;

import com.redsaludandina.identity.internal.application.port.SessionIssuer;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import com.redsaludandina.shared.domain.Require;

/** Renueva la sesión con el refresh token. */
public final class RefreshSessionHandler implements QueryHandler<RefreshSessionQuery, SessionView> {

    private final SessionIssuer sessions;

    public RefreshSessionHandler(SessionIssuer sessions) {
        this.sessions = Require.notNull(sessions, "sessions");
    }

    @Override
    public SessionView handle(RefreshSessionQuery query) {
        return sessions.refresh(Require.text(query.refreshToken(), "refreshToken"));
    }
}
