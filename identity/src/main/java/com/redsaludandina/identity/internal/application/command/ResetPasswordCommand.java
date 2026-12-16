package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.shared.application.cqrs.Command;

/** Cambia la contraseña con el código recibido por correo. */
public record ResetPasswordCommand(String email, String code, String password) implements Command {
}
