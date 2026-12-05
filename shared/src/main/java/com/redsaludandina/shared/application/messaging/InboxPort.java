package com.redsaludandina.shared.application.messaging;

import java.util.UUID;

/**
 * Registro de los eventos que un consumidor ya procesó (puerto de salida). Se usa dentro de la misma
 * transacción que aplica el efecto del evento.
 *
 * Patrón Inbox / Idempotent Consumer: garantiza "efectivamente una vez" sobre una entrega "al menos una
 * vez" (relevo con reintentos, SQS). Implementación: {@code JpaInbox} con una tabla {@code <esquema>.inbox}
 * por servicio consumidor (referral, prescription, insights).
 */
public interface InboxPort {

    /** {@code true} si es la primera vez que este consumidor ve el evento; {@code false} si es un duplicado. */
    boolean registerIfNew(String consumer, UUID eventId);
}
