package com.redsaludandina.identity.internal.domain.service;

import com.redsaludandina.identity.internal.domain.model.AccessDecision;
import com.redsaludandina.identity.internal.domain.model.ClinicalResource;
import com.redsaludandina.identity.internal.domain.model.User;
import java.util.Optional;

/**
 * Servicio de dominio: decide si un usuario puede acceder a un recurso clínico. Un usuario sin perfil
 * de acceso nunca accede (negar por defecto).
 *
 * Patrón DDD: Domain Service (la regla no pertenece a una sola entidad porque incluye el caso "no hay
 * usuario"). Lo invoca AuthorizeAccessHandler; se prueba en RoleTest.
 */
public final class AccessPolicy {

    public AccessDecision evaluate(Optional<User> user, ClinicalResource resource) {
        return user.map(profile -> profile.evaluate(resource))
                .orElseGet(() -> AccessDecision.deny("Usuario sin perfil de acceso"));
    }
}
