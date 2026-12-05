package com.redsaludandina.episode.internal.infrastructure.persistence;

import com.redsaludandina.shared.infrastructure.persistence.outbox.OutboxRecordRepository;

/**
 * Repositorio del outbox de episode (tabla episode.outbox). Lo usan EpisodeUpdater (escritura, vía
 * JpaOutbox + OutboxRecorder) y episodeOutboxRelay (lectura de pendientes y marca de publicados).
 */
public interface EpisodeOutboxRepository extends OutboxRecordRepository<EpisodeOutboxRecord> {
}
