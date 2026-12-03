package com.redsaludandina.referral.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.outbox.OutboxRecordRepository;

public interface ReferralOutboxRepository extends OutboxRecordRepository<ReferralOutboxRecord> {
}
