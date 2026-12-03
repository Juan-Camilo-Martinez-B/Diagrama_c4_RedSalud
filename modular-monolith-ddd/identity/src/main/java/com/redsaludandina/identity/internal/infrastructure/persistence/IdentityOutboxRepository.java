package com.redsaludandina.identity.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.outbox.OutboxRecordRepository;

public interface IdentityOutboxRepository extends OutboxRecordRepository<IdentityOutboxRecord> {
}
