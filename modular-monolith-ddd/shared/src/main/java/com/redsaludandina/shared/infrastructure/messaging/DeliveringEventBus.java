package com.redsaludandina.shared.infrastructure.messaging;

import com.redsaludandina.shared.application.messaging.EventBusPort;
import com.redsaludandina.shared.application.messaging.OutboxMessage;

/**
 * Bus del perfil local: entrega el evento a los consumidores del mismo proceso y después a los
 * servicios remotos. El inbox de cada suscriptor descarta el duplicado si el relevo reintenta.
 *
 * Patrón: Composite de dos destinos. Si cualquiera falla, la excepción sube a OutboxRelay y el mensaje
 * queda pendiente; al reintentar, los consumidores que ya lo habían procesado lo descartan.
 */
public final class DeliveringEventBus implements EventBusPort {

    private final InProcessEventBus local;
    private final RemoteEventPublisher remote;

    public DeliveringEventBus(InProcessEventBus local, RemoteEventPublisher remote) {
        this.local = local;
        this.remote = remote;
    }

    @Override
    public void publish(OutboxMessage message) {
        local.publish(message);
        remote.publish(message);
    }
}
