package com.redsaludandina.shared.application;

/**
 * Una restricción única de la base rechazó un registro que ya existe: otro proceso lo insertó primero
 * (por ejemplo, el mismo episodio con el mismo ULID llegando por dos reintentos a la vez). La
 * transacción se deshizo; para quien llama significa «ya estaba aplicado».
 *
 * Quién la lanza: {@code SpringUnitOfWork} al traducir una DataIntegrityViolationException de Spring. Quién
 * la usa: {@code FailureClassifier} (episode) la convierte en ALREADY_APPLIED durante la sincronización
 * offline; {@code SyncOfflineBatchHandler} la ignora cuando dos envíos guardan el mismo recibo; {@code
 * ErrorHandler} la responde como HTTP 409 con code=DUPLICATE_RECORD. Patrón: traducción de excepciones de
 * infraestructura a excepciones de aplicación (la capa de aplicación no conoce Spring).
 */
public class DuplicateRecordException extends RuntimeException {

    public DuplicateRecordException(String message, Throwable cause) {
        super(message, cause);
    }
}
