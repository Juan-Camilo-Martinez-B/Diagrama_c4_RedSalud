package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.identity.internal.application.port.AccountDirectory;
import com.redsaludandina.identity.internal.application.port.CredentialStore;
import com.redsaludandina.identity.internal.application.port.SignUpRepository;
import com.redsaludandina.identity.internal.domain.model.EmailAddress;
import com.redsaludandina.identity.internal.domain.model.NewPassword;
import com.redsaludandina.identity.internal.domain.model.SignUp;
import com.redsaludandina.shared.application.UnitOfWork;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.Require;
import java.time.Clock;

/**
 * Guarda el registro pendiente y pide a Cognito que envíe el código.
 *
 * Si el correo ya tiene cuenta termina sin hacer nada y sin avisar: la respuesta no dice quién está
 * registrado en un sistema de salud. El pendiente se guarda antes de llamar a Cognito: si la llamada falla
 * sobra una fila, mientras que al revés quedaría un código imposible de confirmar.
 */
public final class SignUpHandler implements CommandHandler<SignUpCommand> {

    private final AccountDirectory accounts;
    private final SignUpRepository signUps;
    private final CredentialStore credentials;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public SignUpHandler(AccountDirectory accounts, SignUpRepository signUps, CredentialStore credentials,
                         UnitOfWork unitOfWork, Clock clock) {
        this.accounts = Require.notNull(accounts, "accounts");
        this.signUps = Require.notNull(signUps, "signUps");
        this.credentials = Require.notNull(credentials, "credentials");
        this.unitOfWork = Require.notNull(unitOfWork, "unitOfWork");
        this.clock = Require.notNull(clock, "clock");
    }

    @Override
    public void handle(SignUpCommand command) {
        EmailAddress email = new EmailAddress(command.email());
        NewPassword password = new NewPassword(command.password());
        SignUp signUp = new SignUp(command.signUpId(), email, clock.instant());
        if (accounts.findUserId(email.value()).isPresent()) {
            return;
        }
        unitOfWork.run(() -> signUps.add(signUp));
        credentials.signUp(signUp.id(), email.value(), password.value());
    }
}
