package com.redsaludandina.identity.internal.application;

/** Cognito frenó la operación por exceso de intentos o de correos. */
public class TooManyAttemptsException extends RuntimeException {

    public TooManyAttemptsException() {
        super("Demasiados intentos. Espera unos minutos y vuelve a probar");
    }
}
