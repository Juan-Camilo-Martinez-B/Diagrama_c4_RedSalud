package com.redsaludandina.identity.internal.application;

/** Inicio o renovación de sesión rechazados. El mensaje no dice qué falló, para no revelar qué cuentas existen. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Credenciales incorrectas o cuenta sin confirmar");
    }
}
