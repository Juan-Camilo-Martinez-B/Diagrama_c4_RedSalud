package com.redsaludandina.episode.api;

import com.redsaludandina.episode.internal.application.command.sync.SyncOfflineBatchCommand;
import com.redsaludandina.episode.internal.application.query.GetSyncResultQuery;
import com.redsaludandina.episode.internal.application.query.SyncResultView;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import com.redsaludandina.shared.infrastructure.web.AuthenticatedUser;
import com.redsaludandina.shared.infrastructure.web.Headers;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sincronización offline de episodios (diagrama de secuencia del caso). Despacha el comando del lote
 * y luego consulta la respuesta R: 201 si el lote se procesó, 200 si se repitió R, 422 si la
 * Idempotency-Key ya se usó con otro lote.
 *
 * Interactúa con SyncOfflineBatchHandler (comando) y GetSyncResultHandler (consulta), e indirectamente con
 * IdempotencyAdvice (422) y ErrorHandler. ADR-003.
 */
@RestController
public class EpisodeSyncController {

    private final CommandHandler<SyncOfflineBatchCommand> syncBatch;
    private final QueryHandler<GetSyncResultQuery, SyncResultView> getSyncResult;

    public EpisodeSyncController(CommandHandler<SyncOfflineBatchCommand> syncBatch,
                                 QueryHandler<GetSyncResultQuery, SyncResultView> getSyncResult) {
        this.syncBatch = syncBatch;
        this.getSyncResult = getSyncResult;
    }

    record SyncBatchRequest(String centerId, List<SyncItemRequest> items) {
    }

    /**
     * POST /episodes/sync con encabezado Idempotency-Key. 201 = lote procesado ahora; 200 = se repitió la
     * respuesta guardada (replayed). La respuesta siempre se lee del recibo persistido, así dos instancias
     * del servicio contestan igual. Un cambio sobre un episodio sin acceso sale REJECTED (FORBIDDEN) y los
     * demás se aplican.
     */
    @PreAuthorize("hasAnyAuthority('GROUP_medicos-rurales')")
    @PostMapping("/episodes/sync")
    ResponseEntity<SyncResultView> sync(@RequestHeader(Headers.IDEMPOTENCY_KEY) String idempotencyKey,
                                        @RequestBody SyncBatchRequest request, @AuthenticatedUser String userId) {
        List<SyncItemRequest> items = Optional.ofNullable(request.items()).orElse(List.of());
        syncBatch.handle(new SyncOfflineBatchCommand(idempotencyKey, request.centerId(), userId,
                items.stream().map(SyncItemRequest::toItem).toList()));
        SyncResultView result = getSyncResult.handle(new GetSyncResultQuery(idempotencyKey.strip()));
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED).body(result);
    }
}
