package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.identity.internal.application.port.CredentialStore;
import com.redsaludandina.identity.internal.application.port.SignUpRepository;
import com.redsaludandina.identity.internal.domain.model.SignUp;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.Require;

/** Reenvía el código de un registro pendiente; si no existe termina igual, sin avisar. */
public final class ResendSignUpCodeHandler implements CommandHandler<ResendSignUpCodeCommand> {

    private final SignUpRepository signUps;
    private final CredentialStore credentials;

    public ResendSignUpCodeHandler(SignUpRepository signUps, CredentialStore credentials) {
        this.signUps = Require.notNull(signUps, "signUps");
        this.credentials = Require.notNull(credentials, "credentials");
    }

    @Override
    public void handle(ResendSignUpCodeCommand command) {
        signUps.findById(SignUp.requireGenerated(command.signUpId()))
                .ifPresent(signUp -> credentials.resendCode(signUp.id()));
    }
}
