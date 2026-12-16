package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.shared.application.cqrs.Command;

/** Cierra la sesión del refresh token. */
public record LogoutCommand(String refreshToken) implements Command {
}
