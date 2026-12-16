package com.redsaludandina.identity.internal.application.port;

import com.redsaludandina.identity.internal.domain.model.EmailAddress;
import com.redsaludandina.identity.internal.domain.model.SignUp;
import java.util.Optional;

/** Registros pendientes de confirmar (puerto de salida). Implementación: JpaSignUpRepository. */
public interface SignUpRepository {

    void add(SignUp signUp);

    Optional<SignUp> findById(String signUpId);

    /** Borra todos los intentos de un correo que ya tiene cuenta. */
    void removeAll(EmailAddress email);
}
