package com.redsaludandina.shared.application;

import java.util.function.Supplier;

/**
 * Límite transaccional de un comando (puerto de salida). Todo lo que ocurre dentro se confirma junto
 * o no se confirma: es lo que permite guardar el agregado y su fila de outbox en la MISMA
 * transacción. La infraestructura lo implementa; la aplicación no depende del framework.
 *
 * Patrón: Unit of Work + Puerto (arquitectura hexagonal). Implementaciones:
 * - {@code SpringUnitOfWork} (infraestructura, producción): envuelve TransactionTemplate.
 * - {@code DirectUnitOfWork} (test-jar de shared): sin transacción, para pruebas de casos de uso.
 * Lo usan todos los CommandHandler (p. ej. EpisodeUpdater, BookSlotHandler, AuthorizeAccessHandler) para
 * guardar el agregado y llamar a {@code OutboxRecorder} en la MISMA transacción (Transactional Outbox,
 * ADR-003).
 */
public interface UnitOfWork {

    /**
     * Ejecuta {@code work} dentro de una transacción. Si algo falla, se deshace todo (agregado + outbox).
     */
    void run(Runnable work);

    /** Para leer algo que el comando necesita (por ejemplo, el agregado) dentro de una transacción. */
    <T> T call(Supplier<T> work);
}
