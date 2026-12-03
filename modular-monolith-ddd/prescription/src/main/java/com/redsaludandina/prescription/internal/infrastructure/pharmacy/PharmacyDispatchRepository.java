package com.redsaludandina.prescription.internal.infrastructure.pharmacy;

import org.springframework.data.repository.Repository;

public interface PharmacyDispatchRepository extends Repository<PharmacyDispatchEntity, String> {

    boolean existsById(String prescriptionId);

    PharmacyDispatchEntity save(PharmacyDispatchEntity dispatch);
}
