package com.redsaludandina.scheduling.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.outbox.OutboxRecordRepository;

/**
 * Repositorio del outbox de scheduling (scheduling.outbox): SlotBooked.
 */
public interface SchedulingOutboxRepository extends OutboxRecordRepository<SchedulingOutboxRecord> {
}
