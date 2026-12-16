package com.redsaludandina.identity.internal.infrastructure.persistence;

import com.redsaludandina.identity.internal.application.port.AccountDirectory;
import java.util.Locale;
import java.util.Optional;

/** Adaptador del puerto {@link AccountDirectory}: los correos se guardan en minúsculas. */
public final class JpaAccountDirectory implements AccountDirectory {

    private final UserJpaRepository jpa;

    public JpaAccountDirectory(UserJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<String> findUserId(String email) {
        return jpa.findIdByEmail(email.toLowerCase(Locale.ROOT));
    }
}
