package com.redsaludandina.identity.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.outbox.OutboxRecordRepository;

/**
 * Repositorio Spring Data concreto del outbox de identity (hereda las consultas de OutboxRecordRepository).
 */
public interface IdentityOutboxRepository extends OutboxRecordRepository<IdentityOutboxRecord> {
}
