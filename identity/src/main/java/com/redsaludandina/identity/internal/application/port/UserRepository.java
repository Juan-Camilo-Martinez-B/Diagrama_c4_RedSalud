package com.redsaludandina.identity.internal.application.port;

import com.redsaludandina.identity.internal.domain.model.User;
import java.util.Optional;

/**
 * Perfiles de acceso de los usuarios (puerto de salida).
 *
 * Implementación: JpaUserRepository. Los perfiles locales se cargan con Flyway
 * (db/local/identity/V1000__sample_users.sql y V1001__administrator.sql); en AWS el {@code sub} de Cognito es el id
 * que se busca aquí.
 */
public interface UserRepository {

    Optional<User> findById(String userId);
}
