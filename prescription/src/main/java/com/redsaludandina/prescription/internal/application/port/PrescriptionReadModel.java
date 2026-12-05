package com.redsaludandina.prescription.internal.application.port;

import com.redsaludandina.prescription.internal.application.query.PrescriptionView;
import java.util.Optional;

/** Lado de lectura de Receta: DTO de lectura (puerto de salida). */
public interface PrescriptionReadModel {

    Optional<PrescriptionView> findById(String prescriptionId);
}
