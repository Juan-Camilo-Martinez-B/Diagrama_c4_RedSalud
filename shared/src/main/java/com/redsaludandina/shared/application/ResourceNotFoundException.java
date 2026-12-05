package com.redsaludandina.shared.application;

/**
 * El caso de uso pidió algo que no existe.
 *
 * La lanzan los handlers de comando y de consulta cuando un repositorio/modelo de lectura devuelve Optional
 * vacío. {@code ErrorHandler} la responde como HTTP 404. En la sincronización offline {@code
 * FailureClassifier} la trata como PENDING/UNAVAILABLE (el agregado puede llegar después).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource) {
        super("No existe " + resource);
    }
}
