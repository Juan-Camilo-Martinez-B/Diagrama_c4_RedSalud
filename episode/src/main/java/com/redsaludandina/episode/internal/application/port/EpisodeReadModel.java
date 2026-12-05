package com.redsaludandina.episode.internal.application.port;

import com.redsaludandina.episode.internal.application.query.EpisodeView;
import java.util.Optional;

/**
 * Lado de lectura del episodio: DTO de lectura, nunca el agregado (puerto de salida).
 *
 * Implementación: JpaEpisodeReadModel (consultas JPQL en EpisodeQueryRepository). CQRS: modelo de lectura
 * separado del repositorio de escritura (EpisodeRepository), aunque compartan tablas.
 */
public interface EpisodeReadModel {

    Optional<EpisodeView> findById(String episodeId);

    Optional<String> attachmentStorageKey(String episodeId, String attachmentId);
}
