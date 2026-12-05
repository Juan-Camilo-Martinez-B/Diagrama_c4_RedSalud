package com.redsaludandina.shared.application;

/**
 * La política de acceso (rol + atributo) negó la operación; lleva la razón de la política.
 *
 * Recorrido: {@code AuthorizeAccessHandler} (identity) la lanza cuando {@code AccessPolicy} niega; {@code
 * AccessApi} la convierte en 403 por medio de {@code ErrorHandler}; del otro lado, {@code
 * HttpAccessChecker} (identity-api) vuelve a construirla al recibir un 403, de modo que episode y legacy
 * ven exactamente la misma excepción que si la política se hubiera evaluado en proceso.
 */
public class ForbiddenAccessException extends RuntimeException {

    public ForbiddenAccessException(String reason) {
        super(reason);
    }
}
