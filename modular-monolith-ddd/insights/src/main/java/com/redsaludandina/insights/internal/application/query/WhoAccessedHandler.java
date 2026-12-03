package com.redsaludandina.insights.internal.application.query;

import com.redsaludandina.insights.internal.application.port.AccessLogReader;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import com.redsaludandina.shared.domain.Require;
import java.util.List;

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
