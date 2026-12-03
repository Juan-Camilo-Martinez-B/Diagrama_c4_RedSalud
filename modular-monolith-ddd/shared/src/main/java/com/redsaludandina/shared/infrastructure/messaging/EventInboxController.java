package com.redsaludandina.shared.infrastructure.messaging;

import com.redsaludandina.shared.application.messaging.OutboxMessage;
import com.redsaludandina.shared.domain.DomainEvent;
import java.time.Clock;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Recibe un evento de otro servicio y lo entrega a los consumidores de este proceso.
 * No vuelve a publicarlo: así un evento no rebota entre servicios.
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

    @PostMapping("/api/events")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void receive(@RequestBody EventNotice notice) {
        DomainEvent event = serializer.fromJson(notice.type(), notice.payload());
        local.publish(new OutboxMessage(notice.eventId(), "remote", notice.eventId().toString(), event,
                clock.instant()));
    }
}
