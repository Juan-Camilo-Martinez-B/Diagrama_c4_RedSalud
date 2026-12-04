package com.redsaludandina.legacy.internal.application.query;

import com.redsaludandina.legacy.internal.application.port.HistoryReadModelReader;
import com.redsaludandina.shared.application.ResourceNotFoundException;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import com.redsaludandina.shared.domain.Require;
import java.time.Clock;

/**
 * Consulta pura sobre el modelo de lectura (con caché de dos niveles); calcula si la copia sigue vigente
 * respecto al reloj actual (view.evaluatedAt).
 */
public final class GetClinicalHistoryHandler implements QueryHandler<GetClinicalHistoryQuery, ClinicalHistoryView> {

    private final HistoryReadModelReader readModel;
    private final Clock clock;

    public GetClinicalHistoryHandler(HistoryReadModelReader readModel, Clock clock) {
        this.readModel = Require.notNull(readModel, "readModel");
        this.clock = Require.notNull(clock, "clock");
    }

    @Override
    public ClinicalHistoryView handle(GetClinicalHistoryQuery query) {
        String patientId = Require.text(query.patientId(), "patientId");
        return readModel.find(patientId)
                .map(view -> view.evaluatedAt(clock.instant()))
                .orElseThrow(() -> new ResourceNotFoundException("el historial de " + patientId));
    }
}
