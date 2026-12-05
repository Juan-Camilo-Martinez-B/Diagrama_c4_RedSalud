package com.redsaludandina.prescription.internal.infrastructure.pharmacy;

import org.springframework.data.repository.Repository;

/**
 * Repositorio de la farmacia simulada (prescription.pharmacy_dispatch), usado por LocalPharmacyGateway.
 */
public interface PharmacyDispatchRepository extends Repository<PharmacyDispatchEntity, String> {

    boolean existsById(String prescriptionId);

    PharmacyDispatchEntity save(PharmacyDispatchEntity dispatch);
}
