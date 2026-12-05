package com.redsaludandina.scheduling.internal.domain.model;

import com.redsaludandina.shared.domain.Require;
import java.time.Instant;

/** Franja horaria de un cupo. */
public record TimeWindow(Instant start, Instant end) {

    public TimeWindow {
        Require.notNull(start, "start");
        Require.notNull(end, "end");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("La franja debe terminar después de empezar");
        }
    }

    /**
     * Un cupo que ya empezó no se puede reservar (SLOT_ALREADY_STARTED en Slot.book).
     */
    public boolean hasStarted(Instant now) {
        return !now.isBefore(start);
    }
}
