package com.redsaludandina.identity.api.client;

/**
 * Contrato publicado de Identidad. Quien lo llama no ve el dominio ni la persistencia de ese servicio.
 *
 * Patrón DDD: Open Host Service (OHS). Es el ÚNICO contrato Java entre servicios (ADR-001): episode y
 * legacy dependen del JAR identity-api, no del servicio identity. ArchUnit ({@code CqrsAndHexagonalTest})
 * prohíbe cualquier otra dependencia entre servicios.
 *
 * Implementación: {@link HttpAccessChecker}. Lo usan AuthorizeEpisodeAccessHandler (episode) y
 * RecordHistoryReadHandler (legacy). En pruebas se reemplaza por una lambda.
 */
public interface AccessChecker {

    /** Termina sin error si la política autoriza. Lanza si el acceso se niega o Identidad no responde. */
    void check(AccessRequest request);
}
