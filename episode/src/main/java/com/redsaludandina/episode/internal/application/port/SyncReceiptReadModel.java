package com.redsaludandina.episode.internal.application.port;

import com.redsaludandina.episode.internal.application.query.SyncResultView;
import java.util.Optional;

/** Lado de lectura de los recibos de sincronización (puerto de salida). */
public interface SyncReceiptReadModel {

    Optional<SyncResultView> find(String idempotencyKey);
}
