package com.redsaludandina.identity.internal.application.query;

import com.redsaludandina.identity.internal.application.InvalidCredentialsException;
import com.redsaludandina.identity.internal.application.port.AccountDirectory;
import com.redsaludandina.identity.internal.application.port.SessionIssuer;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import com.redsaludandina.shared.domain.Require;

/** Busca a quién pertenece el correo y pide los tokens. */
public final class LoginHandler implements QueryHandler<LoginQuery, SessionView> {

    private final AccountDirectory accounts;
    private final SessionIssuer sessions;

    public LoginHandler(AccountDirectory accounts, SessionIssuer sessions) {
        this.accounts = Require.notNull(accounts, "accounts");
        this.sessions = Require.notNull(sessions, "sessions");
    }

    @Override
    public SessionView handle(LoginQuery query) {
        String user = Require.text(query.user(), "user");
        String password = Require.text(query.password(), "password");
        return sessions.login(userIdOf(user), password);
    }

    private String userIdOf(String user) {
        return user.contains("@") ? accounts.findUserId(user).orElseThrow(InvalidCredentialsException::new) : user;
    }
}
