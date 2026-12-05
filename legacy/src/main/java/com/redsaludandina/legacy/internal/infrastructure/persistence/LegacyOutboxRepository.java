package com.redsaludandina.legacy.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.outbox.OutboxRecordRepository;

/**
 * Repositorio del outbox de legacy (legacy.outbox): ClinicalRead de las lecturas del historial.
 */
public interface LegacyOutboxRepository extends OutboxRecordRepository<LegacyOutboxRecord> {
}
