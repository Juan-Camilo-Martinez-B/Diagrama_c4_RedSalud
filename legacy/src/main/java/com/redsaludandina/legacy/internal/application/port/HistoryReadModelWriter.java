package com.redsaludandina.legacy.internal.application.port;

import com.redsaludandina.legacy.internal.domain.model.ClinicalHistory;
import com.redsaludandina.legacy.internal.domain.model.FreshnessMark;
import java.util.Optional;

/** Lado de escritura del modelo de lectura del historial (puerto de salida). */
public interface HistoryReadModelWriter {

    Optional<FreshnessMark> freshnessOf(String patientId);

    void save(ClinicalHistory history);
}
