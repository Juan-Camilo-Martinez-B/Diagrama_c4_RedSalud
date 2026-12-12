package com.redsaludandina.prescription.api;

import com.redsaludandina.prescription.internal.application.query.GetPrescriptionStatusQuery;
import com.redsaludandina.prescription.internal.application.query.PrescriptionView;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lado de lectura de Receta: solo el estado (sin detalle clínico), sin efectos.
 *
 * CQRS lado consulta: GetPrescriptionStatusHandler → JpaPrescriptionReadModel (proyección JPQL).
 */
@RestController
public class PrescriptionQueryController {

    private final QueryHandler<GetPrescriptionStatusQuery, PrescriptionView> getStatus;

    public PrescriptionQueryController(QueryHandler<GetPrescriptionStatusQuery, PrescriptionView> getStatus) {
        this.getStatus = getStatus;
    }

    @PreAuthorize("hasAnyAuthority('GROUP_especialistas', 'GROUP_medicos-rurales')")
    @GetMapping("/prescriptions/{prescriptionId}/status")
    PrescriptionView status(@PathVariable String prescriptionId) {
        return getStatus.handle(new GetPrescriptionStatusQuery(prescriptionId));
    }
}
