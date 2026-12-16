package com.redsaludandina.identity.internal.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Repositorio Spring Data de los perfiles. Solo agrega: cambiar un rol o un centro se hace fuera del monolito. */
public interface UserJpaRepository extends Repository<UserEntity, String> {

    Optional<UserEntity> findById(String id);

    @Query("select user.id from UserEntity user where user.email = :email")
    Optional<String> findIdByEmail(String email);

    UserEntity save(UserEntity user);
}
