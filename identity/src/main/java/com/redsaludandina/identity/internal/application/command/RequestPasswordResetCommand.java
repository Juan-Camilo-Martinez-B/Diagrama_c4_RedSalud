package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.shared.application.cqrs.Command;

/** Envía al correo un código para cambiar la contraseña. */
public record RequestPasswordResetCommand(String email) implements Command {
}
