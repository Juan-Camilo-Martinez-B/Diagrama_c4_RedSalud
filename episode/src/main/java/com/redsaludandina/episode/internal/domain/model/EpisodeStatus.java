package com.redsaludandina.episode.internal.domain.model;

/**
 * Ciclo de vida del episodio: OPEN al abrir, ATTENDED al cerrar la teleconsulta (Episode.markAttended).
 */
public enum EpisodeStatus {
    OPEN,
    ATTENDED
}
