package com.redsaludandina.identity.internal.infrastructure.persistence;

import com.redsaludandina.identity.internal.application.port.UserRepository;
import com.redsaludandina.identity.internal.domain.model.EmailAddress;
import com.redsaludandina.identity.internal.domain.model.User;
import java.util.Optional;

/** Adaptador del puerto {@link UserRepository} sobre Spring Data JPA. */
public final class JpaUserRepository implements UserRepository {

    private final UserJpaRepository jpa;

    public JpaUserRepository(UserJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<User> findById(String userId) {
        return jpa.findById(userId).map(UserEntity::toDomain);
    }

    @Override
    public void add(User user, EmailAddress email) {
        jpa.save(new UserEntity(user, email));
    }
}
