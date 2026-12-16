package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.shared.application.cqrs.Command;

/** Pide otro código para un registro pendiente. */
public record ResendSignUpCodeCommand(String signUpId) implements Command {
}
