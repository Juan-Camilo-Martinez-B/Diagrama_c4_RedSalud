package com.redsaludandina.episode.internal.application.port;

import com.redsaludandina.episode.internal.domain.model.Episode;
import com.redsaludandina.shared.domain.ClinicalId;
import java.util.Optional;

/**
 * Lado de escritura: carga y guarda el agregado {@link Episode} (puerto de salida).
 *
 * Patrón DDD: Repository (uno por agregado). Implementación: JpaEpisodeRepository (mapea Episode ↔
 * EpisodeEntity).
 */
public interface EpisodeRepository {

    boolean exists(ClinicalId episodeId);

    Optional<Episode> findById(ClinicalId episodeId);

    void save(Episode episode);
}
