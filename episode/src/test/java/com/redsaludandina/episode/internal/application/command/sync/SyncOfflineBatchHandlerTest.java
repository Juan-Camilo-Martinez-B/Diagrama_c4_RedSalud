package com.redsaludandina.episode.internal.application.command.sync;

import static com.redsaludandina.TestIds.ulid;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.redsaludandina.episode.internal.application.port.SyncReceiptRepository;
import com.redsaludandina.episode.internal.domain.sync.IdempotencyKeyReusedException;
import com.redsaludandina.episode.internal.domain.sync.ItemResult;
import com.redsaludandina.episode.internal.domain.sync.ItemStatus;
import com.redsaludandina.episode.internal.domain.sync.SyncReceipt;
import com.redsaludandina.shared.application.DirectUnitOfWork;
import com.redsaludandina.shared.application.DuplicateRecordException;
import com.redsaludandina.shared.application.ForbiddenAccessException;
import com.redsaludandina.shared.application.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Secuencia de idempotencia por lote del caso, sin base de datos.
 *
 * Prueba del caso de uso completo con dobles en memoria (repositorio de recibos en un Map, DirectUnitOfWork
 * y handlers que registran lo aplicado). Cubre: orden por agregado, REQUIRES_SERVER, repetición sin
 * reaplicar, mismo lote en otro orden, recibo que sobrevive a otra instancia del handler, 422 por clave
 * reutilizada, carrera con otra entrega, reproceso de pendientes y rechazo de episodios sin acceso.
 */
class SyncOfflineBatchHandlerTest {

    private static final Instant STAMP = Instant.parse("2026-03-01T08:00:00Z");

    private final Map<String, SyncReceipt> stored = new HashMap<>();
    private final List<String> applied = new ArrayList<>();
    private RuntimeException closeFailure;
    private SyncOfflineBatchHandler handler;

    @BeforeEach
    void setUp() {
        SyncReceiptRepository receipts = new SyncReceiptRepository() {
            @Override
            public Optional<SyncReceipt> find(String key) {
                return Optional.ofNullable(stored.get(key));
            }

            @Override
            public void save(SyncReceipt receipt) {
                stored.put(receipt.idempotencyKey(), receipt);
            }
        };
        OfflineChangeTarget target = new OfflineChangeTarget(
                command -> applied.add("open"),
                command -> applied.add("care:" + command.field()),
                command -> applied.add("attach"),
                command -> close(),
                command -> authorize(command.userId()));
        handler = new SyncOfflineBatchHandler(receipts, target, new DirectUnitOfWork(),
                Clock.fixed(STAMP, ZoneOffset.UTC));
    }

    private static void authorize(String userId) {
        if (!"med-1".equals(userId)) {
            throw new ForbiddenAccessException("El recurso es de otro centro");
        }
    }

    private void close() {
        if (closeFailure != null) {
            throw closeFailure;
        }
        applied.add("close");
    }

    private static List<OfflineItem> batch() {
        String episode = ulid(1);
        return List.of(
                new OfflineItem("c3", episode, 3, new OfflineChange.CloseTeleconsultation(episode)),
                new OfflineItem("c1", episode, 1, new OfflineChange.OpenEpisode(episode, "pac-1", null)),
                new OfflineItem("c2", episode, 2, new OfflineChange.RecordCare(episode, "REASON", "Fiebre", STAMP)),
                new OfflineItem("c4", ulid(2), 1, new OfflineChange.BookSlot(ulid(2), ulid(3), "pac-1")));
    }

    private List<ItemStatus> statuses(String key) {
        return stored.get(key).result().items().stream().map(ItemResult::status).toList();
    }

    @Test
    void appliesInAggregateOrderAndRejectsSlotsAtTheEdge() {
        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", batch()));

        assertThat(applied).containsExactly("open", "care:REASON", "close");
        assertThat(statuses("k-1")).containsExactly(ItemStatus.APPLIED, ItemStatus.APPLIED, ItemStatus.APPLIED,
                ItemStatus.REJECTED);
        assertThat(stored.get("k-1").result().items().get(3).code()).isEqualTo(ItemResult.REQUIRES_SERVER);
        assertThat(stored.get("k-1").replayed()).isFalse();
    }

    @Test
    void aUserWithoutAccessCannotChangeTheEpisodeAndIsNotAskedToRetry() {
        String episode = ulid(1);
        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-2", List.of(
                new OfflineItem("c1", episode, 1, new OfflineChange.RecordCare(episode, "REASON", "Fiebre", STAMP)),
                new OfflineItem("c2", episode, 2, new OfflineChange.AttachFile(episode, ulid(2), "EXAM", "key", "hash")),
                new OfflineItem("c3", episode, 3, new OfflineChange.CloseTeleconsultation(episode)),
                new OfflineItem("c4", ulid(3), 1, new OfflineChange.OpenEpisode(ulid(3), "pac-2", null)))));

        assertThat(applied).containsExactly("open");
        assertThat(statuses("k-1")).containsExactly(ItemStatus.REJECTED, ItemStatus.REJECTED, ItemStatus.REJECTED,
                ItemStatus.APPLIED);
        assertThat(stored.get("k-1").result().items().get(0).code()).isEqualTo(ItemResult.FORBIDDEN);
    }

    @Test
    void theSameBatchIsReplayedWithoutApplyingAnything() {
        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", batch()));
        applied.clear();

        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", batch()));

        assertThat(applied).isEmpty();
        assertThat(stored.get("k-1").replayed()).isTrue();
    }

    @Test
    void theSameBatchInAnotherOrderIsTheSameDelivery() {
        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", batch()));
        applied.clear();
        List<OfflineItem> reversed = new ArrayList<>(batch());
        Collections.reverse(reversed);

        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", reversed));

        assertThat(applied).isEmpty();
        assertThat(stored.get("k-1").replayed()).isTrue();
    }

    @Test
    void aNewHandlerReplaysFromTheStoredReceipt() {
        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", batch()));
        applied.clear();
        setUp();

        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", batch()));

        assertThat(applied).isEmpty();
        assertThat(stored.get("k-1").replayed()).isTrue();
    }

    @Test
    void theSameKeyWithAnotherBatchIsRejected() {
        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", batch()));

        assertThatThrownBy(() -> handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", batch().subList(0, 1))))
                .isInstanceOf(IdempotencyKeyReusedException.class);
    }

    @Test
    void aRaceWithAnotherDeliveryCountsAsAlreadyApplied() {
        closeFailure = new DuplicateRecordException("ya existe", null);

        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", batch()));

        assertThat(statuses("k-1").get(0)).isEqualTo(ItemStatus.ALREADY_APPLIED);
    }

    @Test
    void aPendingChangeIsProcessedAgainOnTheNextDelivery() {
        closeFailure = new ResourceNotFoundException("el episodio");
        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", batch()));
        assertThat(statuses("k-1").get(0)).isEqualTo(ItemStatus.PENDING);

        closeFailure = null;
        handler.handle(new SyncOfflineBatchCommand("k-1", "centro-a", "med-1", batch()));

        assertThat(statuses("k-1").get(0)).isEqualTo(ItemStatus.APPLIED);
        assertThat(stored.get("k-1").replayed()).isFalse();
    }
}
