package com.redsaludandina.legacy.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.outbox.OutboxRecordRepository;

public interface LegacyOutboxRepository extends OutboxRecordRepository<LegacyOutboxRecord> {
}
