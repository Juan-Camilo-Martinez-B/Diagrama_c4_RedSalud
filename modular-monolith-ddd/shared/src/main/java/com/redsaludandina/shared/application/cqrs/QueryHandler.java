package com.redsaludandina.shared.application.cqrs;

/**
 * Caso de uso de lectura: un manejador por consulta. Lee de un puerto de lectura que entrega DTO
 * propios del modelo de lectura, sin cargar agregados del dominio.
 *
 * Lee de un puerto *ReadModel (p. ej. EpisodeReadModel, implementado por JpaEpisodeReadModel con una
 * proyección JPQL) y nunca carga el agregado de dominio. Por eso la autorización y la auditoría de una
 * lectura clínica se hacen ANTES con un comando (RecordEpisodeReadCommand), no aquí.
 */
@FunctionalInterface
public interface QueryHandler<Q extends Query<R>, R> {

    R handle(Q query);
}
