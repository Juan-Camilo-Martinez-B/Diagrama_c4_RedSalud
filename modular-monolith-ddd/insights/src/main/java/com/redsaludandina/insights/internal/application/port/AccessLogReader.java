package com.redsaludandina.insights.internal.application.port;

import com.redsaludandina.insights.internal.application.query.AccessLogLine;
import java.util.List;

/** Lado de lectura de la evidencia de accesos (puerto de salida). */
public interface AccessLogReader {

    /** Evidencia del recurso, de la más antigua a la más reciente: lecturas, denegaciones y conflictos. */
    List<AccessLogLine> entriesOf(String resource);
}
