package com.redsaludandina.shared.event;

import com.redsaludandina.shared.domain.DomainEvent;
import java.util.List;

/**
 * Lenguaje Publicado (PL): los únicos eventos que cruzan de un contexto a otro. Es la única vía de
 * comunicación asíncrona entre contextos.
 *
 * Patrón DDD: Published Language (mapa de contextos). Esta lista alimenta a {@code EventSerializer}
 * (SharedConfiguration): un evento que no esté aquí no se puede serializar ni deserializar, así que nadie
 * puede publicar por accidente una clase interna de su dominio.
 *
 * Rutas: quién publica y quién consume cada evento está en la tabla del README y en las propiedades {@code
 * redsalud.events.remote.<Evento>} de cada application-local.properties.
 */
public final class PublishedLanguage {

    public static final List<Class<? extends DomainEvent>> EVENTS = List.of(
            SlotBooked.class,
            PatientAttended.class,
            PrescriptionSigned.class,
            ClinicalRead.class,
            ClinicalValueDiscarded.class,
            ReferralRequested.class,
            ReferralClosed.class,
            AccessDenied.class);

    private PublishedLanguage() {
    }
}
