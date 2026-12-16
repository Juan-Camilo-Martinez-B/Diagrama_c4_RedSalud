package com.redsaludandina.identity.internal.infrastructure.persistence;

import com.redsaludandina.identity.internal.domain.model.EmailAddress;
import com.redsaludandina.identity.internal.domain.model.SignUp;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Fila de identity.sign_up (V1102__account_email.sql). */
@Entity
@Table(schema = "identity", name = "sign_up")
public class SignUpEntity {

    @Id
    private String id;

    @Column(nullable = false)
    private String email;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    protected SignUpEntity() {
    }

    SignUpEntity(SignUp signUp) {
        this.id = signUp.id();
        this.email = signUp.email().value();
        this.requestedAt = signUp.requestedAt();
    }

    SignUp toDomain() {
        return new SignUp(id, new EmailAddress(email), requestedAt);
    }
}
