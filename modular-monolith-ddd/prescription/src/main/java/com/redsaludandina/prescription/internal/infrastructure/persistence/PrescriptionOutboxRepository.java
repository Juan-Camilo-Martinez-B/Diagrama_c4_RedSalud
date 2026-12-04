package com.redsaludandina.prescription.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.outbox.OutboxRecordRepository;

/**
 * Repositorio del outbox de prescription (prescription.outbox): PrescriptionSigned.
 */
public interface PrescriptionOutboxRepository extends OutboxRecordRepository<PrescriptionOutboxRecord> {
}
