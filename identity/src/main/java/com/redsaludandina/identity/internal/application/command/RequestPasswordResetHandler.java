package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.identity.internal.application.TooManyAttemptsException;
import com.redsaludandina.identity.internal.application.port.AccountDirectory;
import com.redsaludandina.identity.internal.application.port.CredentialStore;
import com.redsaludandina.identity.internal.domain.model.EmailAddress;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.Require;

/** Envía el código de recuperación. Termina igual exista o no la cuenta. */
public final class RequestPasswordResetHandler implements CommandHandler<RequestPasswordResetCommand> {

    private final AccountDirectory accounts;
    private final CredentialStore credentials;

    public RequestPasswordResetHandler(AccountDirectory accounts, CredentialStore credentials) {
        this.accounts = Require.notNull(accounts, "accounts");
        this.credentials = Require.notNull(credentials, "credentials");
    }

    @Override
    public void handle(RequestPasswordResetCommand command) {
        accounts.findUserId(new EmailAddress(command.email()).value()).ifPresent(this::sendCode);
    }

    /** El límite de intentos solo ocurre con cuentas reales: contarlo delataría que el correo existe. */
    private void sendCode(String userId) {
        try {
            credentials.requestPasswordReset(userId);
        } catch (TooManyAttemptsException limited) {
            return;
        }
    }
}
