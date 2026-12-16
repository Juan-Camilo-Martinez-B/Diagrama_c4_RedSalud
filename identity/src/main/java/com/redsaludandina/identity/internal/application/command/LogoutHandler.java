package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.identity.internal.application.port.CredentialStore;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.Require;

/** Revoca el refresh token. El access token ya emitido sigue sirviendo hasta que vence. */
public final class LogoutHandler implements CommandHandler<LogoutCommand> {

    private final CredentialStore credentials;

    public LogoutHandler(CredentialStore credentials) {
        this.credentials = Require.notNull(credentials, "credentials");
    }

    @Override
    public void handle(LogoutCommand command) {
        credentials.revoke(Require.text(command.refreshToken(), "refreshToken"));
    }
}
