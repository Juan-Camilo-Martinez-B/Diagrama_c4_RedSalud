package com.redsaludandina.episode.internal.application.port;

import com.redsaludandina.episode.internal.domain.sync.SyncReceipt;
import java.util.Optional;

/**
 * Lado de escritura de los recibos de idempotencia por lote (puerto de salida).
 *
 * Implementación: JpaSyncReceiptRepository (R guardada como JSON). La clave es UNIQUE en la base.
 */
public interface SyncReceiptRepository {

    Optional<SyncReceipt> find(String idempotencyKey);

    void save(SyncReceipt receipt);
}
