package com.redsaludandina.prescription.internal.application.command;

import com.redsaludandina.shared.application.cqrs.Command;
import com.redsaludandina.shared.domain.ClinicalId;

/**
 * Agrega un medicamento (nombre, dosis, indicación) a una receta en borrador. Lo atiende
 * AddMedicationHandler.
 */
public record AddMedicationCommand(ClinicalId prescriptionId, String name, String dose, String instructions)
        implements Command {
}
