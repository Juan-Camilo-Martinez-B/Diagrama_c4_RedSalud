package com.redsaludandina.identity.internal.infrastructure.persistence;

import com.redsaludandina.identity.internal.application.port.SignUpRepository;
import com.redsaludandina.identity.internal.domain.model.EmailAddress;
import com.redsaludandina.identity.internal.domain.model.SignUp;
import java.util.Optional;

/** Adaptador del puerto {@link SignUpRepository} sobre Spring Data JPA. */
public final class JpaSignUpRepository implements SignUpRepository {

    private final SignUpJpaRepository jpa;

    public JpaSignUpRepository(SignUpJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void add(SignUp signUp) {
        jpa.save(new SignUpEntity(signUp));
    }

    @Override
    public Optional<SignUp> findById(String signUpId) {
        return jpa.findById(signUpId).map(SignUpEntity::toDomain);
    }

    @Override
    public void removeAll(EmailAddress email) {
        jpa.deleteByEmail(email.value());
    }
}
