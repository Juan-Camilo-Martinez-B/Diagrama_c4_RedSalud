package com.redsaludandina.episode.internal.application.command.sync;

import com.redsaludandina.episode.internal.domain.sync.ItemResult;
import com.redsaludandina.episode.internal.domain.sync.SyncResult;
import com.redsaludandina.shared.domain.Require;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Aplica los cambios de un lote en orden por agregado y secuencia. Si un cambio queda pendiente, los
 * siguientes del MISMO agregado también quedan pendientes (no se aplica «cerrar» sin «abrir»); los de
 * otros agregados siguen. Cada cambio se aplica en su propia transacción.
 */
final class SyncBatchProcessor {

    private final OfflineChangeTarget target;

    SyncBatchProcessor(OfflineChangeTarget target) {
        this.target = Require.notNull(target, "target");
    }

    /**
     * Devuelve los resultados en el ORDEN ORIGINAL del lote aunque se apliquen ordenados por agregado.
     */
    SyncResult process(BatchOrigin origin, List<OfflineItem> items) {
        ItemResult[] results = new ItemResult[items.size()];
        Set<String> stoppedAggregates = new HashSet<>();
        for (int index : inAggregateOrder(items)) {
            results[index] = processInOrder(origin, items.get(index), stoppedAggregates);
        }
        return new SyncResult(List.of(results));
    }

    private static List<Integer> inAggregateOrder(List<OfflineItem> items) {
        return IntStream.range(0, items.size()).boxed()
                .sorted(Comparator.comparing((Integer index) -> String.valueOf(items.get(index).aggregateId()))
                        .thenComparingLong(index -> items.get(index).sequence()))
                .toList();
    }

    /**
     * Si el agregado quedó detenido por un pendiente anterior, este cambio también queda pendiente
     * (ORDER_PENDING) para no aplicar, por ejemplo, "cerrar" sin "abrir".
     */
    private ItemResult processInOrder(BatchOrigin origin, OfflineItem item, Set<String> stoppedAggregates) {
        ItemResult result = stoppedAggregates.contains(item.aggregateId())
                ? ItemResult.pending(item.changeId(), ItemResult.ORDER_PENDING,
                        "Espera a que se aplique un cambio anterior del mismo agregado")
                : apply(origin, item);
        if (result.isPending()) {
            stoppedAggregates.add(item.aggregateId());
        }
        return result;
    }

    /**
     * Cada cambio corre su propio handler (y su propia transacción). Cualquier excepción se clasifica.
     */
    private ItemResult apply(BatchOrigin origin, OfflineItem item) {
        try {
            Require.notNull(item.change(), "change").applyTo(target, origin);
            return ItemResult.applied(item.changeId());
        } catch (RuntimeException failure) {
            return FailureClassifier.classify(item.changeId(), failure);
        }
    }
}
