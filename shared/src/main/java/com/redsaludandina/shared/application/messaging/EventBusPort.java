package com.redsaludandina.shared.application.messaging;

/**
 * Bus de eventos del dominio. Lanza una excepción si no pudo publicar.
 *
 * Puerto de salida (hexagonal) por el que {@link OutboxRelay} publica. Implementaciones elegidas en tiempo
 * de arranque según {@code redsalud.messaging.type}:
 * - {@code DeliveringEventBus} (local): consumidores del proceso + POST /api/events a otros servicios.
 * - {@code SqsFifoPublisher} (aws): cola SQS FIFO.
 * - {@code InProcessEventBus}: solo consumidores locales (lo usa también el receptor de SQS).
 * El dominio y la aplicación no saben cuál está activa (Strategy por configuración).
 */
public interface EventBusPort {

    void publish(OutboxMessage message);
}
