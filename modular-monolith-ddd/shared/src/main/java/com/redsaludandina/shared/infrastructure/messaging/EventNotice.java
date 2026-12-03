package com.redsaludandina.shared.infrastructure.messaging;

import java.util.UUID;

/** Sobre con el que un servicio entrega un evento a otro por HTTP. {@code payload} es el JSON del evento. */
public record EventNotice(UUID eventId, String type, String payload) {
}
