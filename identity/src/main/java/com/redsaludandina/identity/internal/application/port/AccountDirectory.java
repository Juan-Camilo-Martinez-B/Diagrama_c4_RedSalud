package com.redsaludandina.identity.internal.application.port;

import java.util.Optional;

/**
 * Qué usuario corresponde a un correo (puerto de lectura). El pool de Cognito solo conoce ids de usuario, así
 * que esta correspondencia vive en identity.
 */
public interface AccountDirectory {

    Optional<String> findUserId(String email);
}
