package com.redsaludandina.shared.infrastructure.messaging;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Destinos HTTP de cada evento del lenguaje publicado. La clave es el nombre del evento
 * ({@code SlotBooked}, {@code ClinicalRead}) y el valor es una lista de URLs separadas por coma.
 *
 * Se llena desde propiedades como {@code redsalud.events.remote.SlotBooked=http://localhost:8085,
 * http://localhost:8087} (ver application-local.properties de cada servicio). Lo usa RemoteEventPublisher.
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
