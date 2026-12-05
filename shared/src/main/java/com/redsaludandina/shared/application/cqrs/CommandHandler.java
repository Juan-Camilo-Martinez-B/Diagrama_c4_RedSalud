package com.redsaludandina.shared.application.cqrs;

/**
 * Caso de uso de escritura: un manejador por comando (responsabilidad única). Trabaja sobre el
 * agregado y su repositorio; nunca devuelve datos.
 *
 * Patrones: Command Handler (CQRS) + Caso de uso (Clean/Hexagonal). Cada implementación recibe sus
 * dependencias por constructor (puertos: repositorios, UnitOfWork, OutboxRecorder, Clock) y se registra
 * como @Bean en la *Configuration de infraestructura de su servicio, nunca con anotaciones de Spring: así
 * la capa de aplicación queda libre del framework.
 */
@FunctionalInterface
public interface CommandHandler<C extends Command> {

    /**
     * Aplica el comando. No devuelve nada: el resultado se consulta luego con un {@link QueryHandler} (p.
     * ej. EpisodeSyncController despacha SyncOfflineBatchCommand y luego GetSyncResultQuery).
     */
    void handle(C command);
}
