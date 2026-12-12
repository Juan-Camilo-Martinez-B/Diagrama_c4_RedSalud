package com.redsaludandina.shared.infrastructure.messaging;

import com.redsaludandina.shared.application.messaging.OutboxMessage;
import com.redsaludandina.shared.domain.DomainEvent;
import java.time.Clock;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Recibe un evento de otro servicio y lo entrega a los consumidores de este proceso.
 * No vuelve a publicarlo: así un evento no rebota entre servicios.
 *
 * Es el lado receptor de RemoteEventPublisher (perfil local). Vive en shared, así que cada servicio expone
 * POST /api/events. Interactúa con EventSerializer y con InProcessEventBus; la idempotencia la dan los
 * consumidores mediante su Inbox (el mismo eventId llega en cada reintento).
 */
@RestController
public class EventInboxController {

    private final EventSerializer serializer;
    private final InProcessEventBus local;
    private final Clock clock;

    public EventInboxController(EventSerializer serializer, InProcessEventBus local, Clock clock) {
        this.serializer = serializer;
        this.local = local;
        this.clock = clock;
    }

    /**
     * Deserializa por nombre de tipo y entrega a los consumidores locales. Si alguno falla,
     * InProcessEventBus lanza → respuesta 5xx → el emisor reintenta en su próximo relevo.
     */
    @PreAuthorize("denyAll()")
    @PostMapping("/api/events")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void receive(@RequestBody EventNotice notice) {
        DomainEvent event = serializer.fromJson(notice.type(), notice.payload());
        local.publish(new OutboxMessage(notice.eventId(), "remote", notice.eventId().toString(), event,
                clock.instant()));
    }
}
