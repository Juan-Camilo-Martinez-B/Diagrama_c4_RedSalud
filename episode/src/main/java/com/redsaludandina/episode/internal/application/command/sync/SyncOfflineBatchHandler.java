package com.redsaludandina.episode.internal.application.command.sync;

import com.redsaludandina.episode.internal.application.port.SyncReceiptRepository;
import com.redsaludandina.episode.internal.domain.sync.SyncReceipt;
import com.redsaludandina.episode.internal.domain.sync.SyncResult;
import com.redsaludandina.shared.application.DuplicateRecordException;
import com.redsaludandina.shared.application.UnitOfWork;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.Require;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

/**
 * Sincronización idempotente por lote (diagrama de secuencia del caso):
 *
 * <ol>
 *   <li>Busca el recibo de la Idempotency-Key. Si existe con otro lote, rechaza (422).</li>
 *   <li>Si existe con R definitiva, solo marca el envío como repetición: no aplica nada.</li>
 *   <li>Si no, aplica los cambios y guarda el recibo con la huella del lote y R.</li>
 * </ol>
 *
 * Interactúa con: BatchFingerprint (SHA-256), SyncReceiptRepository (JpaSyncReceiptRepository →
 * episode.sync_receipt), SyncBatchProcessor (aplica los cambios), UnitOfWork y Clock. Probado en
 * SyncOfflineBatchHandlerTest. Patrón: Idempotency Key con recibo persistente (sobrevive reinicios).
 */
public final class SyncOfflineBatchHandler implements CommandHandler<SyncOfflineBatchCommand> {

    private final SyncReceiptRepository receipts;
    private final SyncBatchProcessor processor;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public SyncOfflineBatchHandler(SyncReceiptRepository receipts, OfflineChangeTarget target, UnitOfWork unitOfWork,
                                   Clock clock) {
        this.receipts = Require.notNull(receipts, "receipts");
        this.processor = new SyncBatchProcessor(target);
        this.unitOfWork = Require.notNull(unitOfWork, "unitOfWork");
        this.clock = Require.notNull(clock, "clock");
    }

    /**
     * 1) validar clave y calcular huella; 2) si hay recibo con otra huella → 422; 3) si hay recibo
     * definitivo → guardar como repetición y salir; 4) si no, procesar y guardar el recibo nuevo.
     */
    @Override
    public void handle(SyncOfflineBatchCommand command) {
        String key = SyncReceipt.validKey(command.idempotencyKey());
        BatchOrigin origin = new BatchOrigin(command.centerId(), command.userId());
        List<OfflineItem> items = Require.notNull(command.items(), "items");
        String batchHash = BatchFingerprint.of(origin.centerId(), items);
        Optional<SyncReceipt> previous = unitOfWork.call(() -> receipts.find(key));
        previous.ifPresent(receipt -> receipt.requireSameBatch(batchHash));
        if (previous.filter(SyncReceipt::canReplay).isPresent()) {
            save(previous.get().asReplay());
            return;
        }
        SyncResult result = processor.process(origin, items);
        save(SyncReceipt.first(key, batchHash, result, clock.instant()));
    }

    /** Si otro envío simultáneo con la misma clave guardó primero, su recibo es igual de válido. */
    private void save(SyncReceipt receipt) {
        try {
            unitOfWork.run(() -> receipts.save(receipt));
        } catch (DuplicateRecordException concurrentDelivery) {
            return;
        }
    }
}
