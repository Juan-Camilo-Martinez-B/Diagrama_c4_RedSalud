package com.redsaludandina.referral.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.inbox.InboxRecordRepository;

/**
 * Repositorio del inbox de referral (referral.inbox), usado por los consumidores de SlotBooked y
 * PatientAttended.
 */
public interface ReferralInboxRepository extends InboxRecordRepository<ReferralInboxRecord> {
}
