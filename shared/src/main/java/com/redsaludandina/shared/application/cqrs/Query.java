package com.redsaludandina.shared.application.cqrs;

/**
 * Pregunta sobre el estado del sistema que devuelve un modelo de lectura {@code R}. Una consulta no
 * tiene efectos: no cambia estado, no escribe en el outbox y no toca los agregados (CQRS).
 *
 * Interfaz marcadora del lado de LECTURA de CQRS. {@code R} es el DTO de vista (EpisodeView,
 * PrescriptionView, AvailableSlotView...). Las consultas viven en {@code
 * <servicio>.internal.application.query}. La regla «las consultas no escriben» la comprueba ArchUnit en
 * {@code CqrsAndHexagonalTest} (un QueryHandler no puede depender de repositorios de escritura,
 * OutboxRecorder ni UnitOfWork).
 */
public interface Query<R> {
}
