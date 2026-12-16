package com.redsaludandina.episode.internal.application.command.sync;

import com.redsaludandina.shared.application.cqrs.Command;
import java.util.List;

/**
 * Sincroniza un lote de cambios offline que un usuario envía desde un centro (POST /episodes/sync). La Idempotency-Key
 * identifica el lote: reenviarlo no vuelve a aplicar nada. La respuesta R se consulta después con
 * {@code GetSyncResultQuery} (el comando no devuelve datos).
 */
public record SyncOfflineBatchCommand(String idempotencyKey, String centerId, String userId, List<OfflineItem> items)
        implements Command {
}
