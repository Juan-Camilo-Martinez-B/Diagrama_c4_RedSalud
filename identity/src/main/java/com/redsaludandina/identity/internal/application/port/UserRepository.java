package com.redsaludandina.identity.internal.application.port;

import com.redsaludandina.identity.internal.domain.model.EmailAddress;
import com.redsaludandina.identity.internal.domain.model.User;
import java.util.Optional;

/**
 * Perfiles de acceso de los usuarios (puerto de salida).
 *
 * Implementación: JpaUserRepository. Los perfiles de ejemplo se cargan con Flyway (db/local/identity) y los de
 * quienes se registran se agregan al confirmar el correo. Con Cognito, el {@code username} del token es el id
 * que se busca aquí.
 */
public interface UserRepository {

    Optional<User> findById(String userId);

    /** Agrega el perfil de una cuenta confirmada. El correo es único. */
    void add(User user, EmailAddress email);
}
