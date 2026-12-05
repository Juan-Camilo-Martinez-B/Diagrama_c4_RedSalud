package com.redsaludandina.prescription.internal.infrastructure.persistence;

import com.redsaludandina.prescription.internal.application.query.PrescriptionView;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio Spring Data del lado de LECTURA de Receta: proyecta directo al DTO.
 *
 * CQRS: proyección "select new ...PrescriptionView(...)" sin cargar el agregado ni los medicamentos.
 */
public interface PrescriptionQueryRepository extends Repository<PrescriptionEntity, String> {

    @Query("select new com.redsaludandina.prescription.internal.application.query.PrescriptionView("
            + "p.id, p.episodeId, case when p.signedAt is null then 'DRAFT' else 'SIGNED' end,"
            + " size(p.medications), p.signedAt, p.sentToPharmacyAt)"
            + " from PrescriptionEntity p where p.id = :id")
    Optional<PrescriptionView> findView(@Param("id") String id);
}
