package com.redsaludandina.identity.api.client;

/**
 * Pregunta que otro servicio hace a Identidad: si este usuario puede ver este recurso.
 * El cuerpo viaja en {@code POST /api/access-checks}.
 *
 * Lo deserializa AccessApi (identity) y lo traduce a AuthorizeAccessCommand. {@code specialty} es opcional
 * (nulo = el recurso no exige especialidad).
 */
public record AccessRequest(String userId, String resource, String patientId, String centerId, String specialty) {
}
