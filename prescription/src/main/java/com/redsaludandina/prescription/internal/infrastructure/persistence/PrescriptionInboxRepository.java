package com.redsaludandina.prescription.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.inbox.InboxRecordRepository;

/**
 * Repositorio del inbox de prescription (prescription.inbox), usado por SendToPharmacyOnPrescriptionSigned.
 */
public interface PrescriptionInboxRepository extends InboxRecordRepository<PrescriptionInboxRecord> {
}
