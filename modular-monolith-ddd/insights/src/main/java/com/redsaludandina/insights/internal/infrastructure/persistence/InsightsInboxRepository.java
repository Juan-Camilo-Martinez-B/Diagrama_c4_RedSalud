package com.redsaludandina.insights.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.inbox.InboxRecordRepository;

/**
 * Repositorio del inbox de insights (insights.inbox). Lo usan las IndicatorProjection vía JpaInbox para no
 * contar dos veces el mismo evento.
 */
public interface InsightsInboxRepository extends InboxRecordRepository<InsightsInboxRecord> {
}
