package com.redsaludandina.scheduling.internal.application.port;

import com.redsaludandina.scheduling.internal.application.query.AvailableSlotView;
import java.time.Instant;
import java.util.List;

/**
 * Lado de lectura de Agenda: devuelve DTO de lectura, nunca el agregado (puerto de salida).
 *
 * Implementación: JpaSlotReadModel (SlotQueryRepository).
 */
public interface SlotReadModel {

    List<AvailableSlotView> availableFor(String specialistId, Instant from);
}
