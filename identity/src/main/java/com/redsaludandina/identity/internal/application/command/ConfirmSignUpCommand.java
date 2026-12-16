package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.shared.application.cqrs.Command;

/** Confirma un registro con el código recibido por correo. */
public record ConfirmSignUpCommand(String signUpId, String code) implements Command {
}
