package com.redsaludandina.insights.internal.application.query;

import com.redsaludandina.insights.internal.application.port.AccessLogReader;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import com.redsaludandina.shared.domain.Require;
import java.util.List;

/**
 * Consulta pura de la evidencia de un recurso (ADR-004): lee de AccessLogReader (JPA en local o
 * S3ObjectLockAccessLog en aws) y devuelve lecturas, denegaciones y conflictos en orden cronológico.
 */
public final class WhoAccessedHandler implements QueryHandler<WhoAccessedQuery, List<AccessLogLine>> {

    private final AccessLogReader accessLog;

    public WhoAccessedHandler(AccessLogReader accessLog) {
        this.accessLog = Require.notNull(accessLog, "accessLog");
    }

    @Override
    public List<AccessLogLine> handle(WhoAccessedQuery query) {
        return accessLog.entriesOf(Require.text(query.resource(), "resource"));
    }
}
