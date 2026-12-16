package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.identity.internal.domain.model.SignUp;
import com.redsaludandina.shared.application.cqrs.Command;

/**
 * Registra un paciente con su correo.
 *
 * @param signUpId id del intento, generado por el servidor; confirma el registro y luego identifica al paciente
 */
public record SignUpCommand(String signUpId, String email, String password) implements Command {

    public static SignUpCommand withNewId(String email, String password) {
        return new SignUpCommand(SignUp.newId(), email, password);
    }
}
