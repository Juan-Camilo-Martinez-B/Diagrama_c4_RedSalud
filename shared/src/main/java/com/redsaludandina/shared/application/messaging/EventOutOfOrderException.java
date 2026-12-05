package com.redsaludandina.shared.application.messaging;

/**
 * El evento llegó antes que otro del que depende. El adaptador consumidor debe reintentarlo más tarde
 * en vez de descartarlo.
 *
 * Ejemplo: en referral, PatientAttended puede llegar antes que SlotBooked. El consumidor lanza esta
 * excepción, InProcessEventBus la registra como falla y el mensaje sigue pendiente en el outbox del emisor
 * (o visible otra vez en SQS), así que se reintenta en el siguiente relevo.
 */
public class EventOutOfOrderException extends RuntimeException {

    public EventOutOfOrderException(String message) {
        super(message);
    }
}
