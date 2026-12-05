package com.redsaludandina.shared.domain;

import java.time.Instant;

/**
 * Hecho del dominio que ya ocurrió y que otros contextos pueden consumir.
 *
 * Los eventos concretos que cruzan servicios están en {@code shared.event} y se enumeran en {@code
 * PublishedLanguage}. Son records inmutables que se serializan a JSON con EventSerializer.
 */
public interface DomainEvent {

    Instant occurredAt();
}
