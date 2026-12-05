package com.redsaludandina.legacy.internal.infrastructure.acl.job;

import java.util.Optional;
import org.springframework.data.repository.Repository;

/**
 * Guarda la marca de la última corrida del job nocturno (legacy.job_state) para leer solo lo cambiado.
 */
public interface JobStateRepository extends Repository<JobStateEntity, String> {

    Optional<JobStateEntity> findById(String name);

    JobStateEntity save(JobStateEntity state);
}
