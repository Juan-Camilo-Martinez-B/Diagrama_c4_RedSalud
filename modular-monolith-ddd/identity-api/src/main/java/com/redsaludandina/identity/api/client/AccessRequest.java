package com.redsaludandina.identity.api.client;

/**
 * Pregunta que otro servicio hace a Identidad: si este usuario puede ver este recurso.
 * El cuerpo viaja en {@code POST /api/access-checks}.
 */
public record AccessRequest(String userId, String resource, String patientId, String centerId, String specialty) {
}
