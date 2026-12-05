package com.redsaludandina.scheduling.internal.domain.model;

/**
 * Estado derivado del cupo: AVAILABLE sin reserva, BOOKED con reserva (Slot.status()).
 */
public enum SlotStatus {
    AVAILABLE,
    BOOKED
}
