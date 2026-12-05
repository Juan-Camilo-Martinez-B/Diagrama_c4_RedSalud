package com.redsaludandina.shared.domain;

import java.time.Instant;

/**
 * Sello de tiempo con el que un centro registró un dato, incluso sin conexión (Caso §4). Ordena los
 * cambios para last-writer-wins; si dos centros coinciden en el instante, desempata el id del centro
 * para que el resultado sea el mismo en cualquier servidor.
 *
 * Lo usan ClinicalValue y LastWriterWins (episode) y viaja dentro de ClinicalValueDiscarded hacia insights.
 * El orden total (instante, luego centro) hace que la resolución de conflictos sea determinista: dos
 * instancias del servicio llegan al mismo ganador (ADR-003).
 */
public record CenterStamp(String centerId, Instant instant) implements Comparable<CenterStamp> {

    public CenterStamp {
        centerId = Require.text(centerId, "centerId");
        Require.notNull(instant, "instant");
    }

    /**
     * Orden total: primero por instante; ante empate, por id de centro (desempate estable).
     */
    @Override
    public int compareTo(CenterStamp other) {
        int byInstant = instant.compareTo(other.instant);
        return byInstant != 0 ? byInstant : centerId.compareTo(other.centerId);
    }

    public boolean isAfter(CenterStamp other) {
        return compareTo(other) > 0;
    }
}
