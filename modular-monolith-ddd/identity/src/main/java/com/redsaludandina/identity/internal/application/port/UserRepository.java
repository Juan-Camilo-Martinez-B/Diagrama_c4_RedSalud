package com.redsaludandina.identity.internal.application.port;

import com.redsaludandina.identity.internal.domain.model.User;
import java.util.Optional;

/** Perfiles de acceso de los usuarios (puerto de salida). */
public interface UserRepository {

    Optional<User> findById(String userId);
}
