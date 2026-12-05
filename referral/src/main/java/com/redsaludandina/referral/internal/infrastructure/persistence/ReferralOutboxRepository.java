package com.redsaludandina.referral.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.outbox.OutboxRecordRepository;

/**
 * Repositorio del outbox de referral (referral.outbox): ReferralRequested y ReferralClosed.
 */
public interface ReferralOutboxRepository extends OutboxRecordRepository<ReferralOutboxRecord> {
}
