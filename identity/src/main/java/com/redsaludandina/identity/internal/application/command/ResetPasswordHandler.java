package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.identity.internal.application.InvalidCodeException;
import com.redsaludandina.identity.internal.application.port.AccountDirectory;
import com.redsaludandina.identity.internal.application.port.CredentialStore;
import com.redsaludandina.identity.internal.domain.model.EmailAddress;
import com.redsaludandina.identity.internal.domain.model.NewPassword;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.Require;

/** Cambia la contraseña. Un correo sin cuenta responde lo mismo que un código equivocado. */
public final class ResetPasswordHandler implements CommandHandler<ResetPasswordCommand> {

    private final AccountDirectory accounts;
    private final CredentialStore credentials;

    public ResetPasswordHandler(AccountDirectory accounts, CredentialStore credentials) {
        this.accounts = Require.notNull(accounts, "accounts");
        this.credentials = Require.notNull(credentials, "credentials");
    }

    @Override
    public void handle(ResetPasswordCommand command) {
        EmailAddress email = new EmailAddress(command.email());
        String code = Require.text(command.code(), "code");
        NewPassword password = new NewPassword(command.password());
        String userId = accounts.findUserId(email.value()).orElseThrow(InvalidCodeException::new);
        credentials.resetPassword(userId, code, password.value());
    }
}
