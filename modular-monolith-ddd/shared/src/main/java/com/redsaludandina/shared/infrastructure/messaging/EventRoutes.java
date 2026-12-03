package com.redsaludandina.shared.infrastructure.messaging;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Destinos HTTP de cada evento del lenguaje publicado. La clave es el nombre del evento
 * ({@code SlotBooked}, {@code ClinicalRead}) y el valor es una lista de URLs separadas por coma.
 */
@ConfigurationProperties(prefix = "redsalud.events")
public class EventRoutes {

    private Map<String, String> remote = new LinkedHashMap<>();

    public Map<String, String> getRemote() {
        return remote;
    }

    public void setRemote(Map<String, String> remote) {
        this.remote = remote == null ? new LinkedHashMap<>() : remote;
    }
}
