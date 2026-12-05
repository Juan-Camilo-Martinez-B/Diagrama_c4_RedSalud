package com.redsaludandina.shared.application.cqrs;

/**
 * Intención de cambiar el estado del sistema. Un comando no devuelve datos: si se aplica termina sin
 * resultado y, si no, lanza una excepción (CQRS).
 *
 * Interfaz marcadora del lado de ESCRITURA de CQRS. Cada servicio declara sus comandos como records
 * inmutables en {@code <servicio>.internal.application.command} (p. ej. OpenEpisodeCommand,
 * BookSlotCommand, SignPrescriptionCommand). Los controladores *CommandController los construyen a partir
 * del JSON y los despachan a su {@link CommandHandler}.
 *
 * ArchUnit ({@code CqrsAndHexagonalTest}) verifica que los comandos vivan en el paquete correcto.
 */
public interface Command {
}
