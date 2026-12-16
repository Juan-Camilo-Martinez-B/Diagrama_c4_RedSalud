package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.identity.internal.application.InvalidCodeException;
import com.redsaludandina.identity.internal.application.port.CredentialStore;
import com.redsaludandina.identity.internal.application.port.SignUpRepository;
import com.redsaludandina.identity.internal.application.port.UserRepository;
import com.redsaludandina.identity.internal.domain.model.SignUp;
import com.redsaludandina.shared.application.UnitOfWork;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.Require;

/**
 * Confirma el código en Cognito, da el grupo pacientes y crea el perfil en la base.
 *
 * Son dos sistemas sin transacción común, así que cada paso se puede repetir: si algo falla a mitad, volver a
 * enviar la misma confirmación termina el registro. El perfil va al final; sin él la cuenta no accede a nada.
 */
public final class ConfirmSignUpHandler implements CommandHandler<ConfirmSignUpCommand> {

    private final SignUpRepository signUps;
    private final UserRepository users;
    private final CredentialStore credentials;
    private final UnitOfWork unitOfWork;

    public ConfirmSignUpHandler(SignUpRepository signUps, UserRepository users, CredentialStore credentials,
                                UnitOfWork unitOfWork) {
        this.signUps = Require.notNull(signUps, "signUps");
        this.users = Require.notNull(users, "users");
        this.credentials = Require.notNull(credentials, "credentials");
        this.unitOfWork = Require.notNull(unitOfWork, "unitOfWork");
    }

    @Override
    public void handle(ConfirmSignUpCommand command) {
        String signUpId = SignUp.requireGenerated(command.signUpId());
        String code = Require.text(command.code(), "code");
        if (users.findById(signUpId).isEmpty()) {
            confirm(signUps.findById(signUpId).orElseThrow(InvalidCodeException::new), code);
        }
    }

    private void confirm(SignUp signUp, String code) {
        credentials.confirm(signUp.id(), code);
        credentials.grantPatientGroup(signUp.id());
        unitOfWork.run(() -> {
            users.add(signUp.toPatient(), signUp.email());
            signUps.removeAll(signUp.email());
        });
    }
}
