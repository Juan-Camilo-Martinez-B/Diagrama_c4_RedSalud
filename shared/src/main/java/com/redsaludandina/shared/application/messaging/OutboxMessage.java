package com.redsaludandina.shared.application.messaging;

import com.redsaludandina.shared.domain.DomainEvent;
import com.redsaludandina.shared.domain.Require;
import java.time.Instant;
import java.util.UUID;

/**
 * Sobre de un evento de dominio guardado en el outbox. El {@code eventId} es la identidad del evento
 * en todo el sistema: los consumidores lo usan para descartar duplicados.
 *
 * Viaja así: OutboxRecorder lo crea → JpaOutbox lo guarda como fila (OutboxRecordEntity, JSON del evento
 * vía EventSerializer) → OutboxRelay lo lee y lo pasa a EventBusPort → el receptor lo vuelve a armar
 * (EventInboxController o SqsFifoReceiver) y lo entrega a los EventConsumer. {@code context:aggregateId} es
 * además el grupo FIFO de SQS (orden por agregado).
 */
public record OutboxMessage(UUID eventId, String context, String aggregateId, DomainEvent event,
                            Instant recordedAt) {

    public OutboxMessage {
        Require.notNull(eventId, "eventId");
        context = Require.text(context, "context");
        aggregateId = Require.text(aggregateId, "aggregateId");
        Require.notNull(event, "event");
        Require.notNull(recordedAt, "recordedAt");
    }

    /** Nombre del evento en el lenguaje publicado (SlotBooked, ClinicalRead...). */
    public String type() {
        return event.getClass().getSimpleName();
    }
}
