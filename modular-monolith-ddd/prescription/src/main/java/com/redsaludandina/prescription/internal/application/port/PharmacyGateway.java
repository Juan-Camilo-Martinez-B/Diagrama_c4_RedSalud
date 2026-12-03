package com.redsaludandina.prescription.internal.application.port;

import com.redsaludandina.prescription.internal.domain.model.Prescription;

/** Farmacia del centro (puerto de salida). La entrega es eventual: una cola en AWS, un registro en local. */
public interface PharmacyGateway {

    void send(Prescription prescription);
}
