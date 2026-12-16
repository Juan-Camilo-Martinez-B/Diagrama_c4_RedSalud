package com.redsaludandina.identity.internal.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.repository.Repository;

/** Repositorio Spring Data de los registros pendientes. */
public interface SignUpJpaRepository extends Repository<SignUpEntity, String> {

    Optional<SignUpEntity> findById(String id);

    SignUpEntity save(SignUpEntity signUp);

    void deleteByEmail(String email);
}
