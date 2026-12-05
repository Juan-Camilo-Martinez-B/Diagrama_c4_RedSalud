package com.redsaludandina.insights.internal.infrastructure.persistence;

import com.redsaludandina.insights.internal.application.port.AccessLogReader;
import com.redsaludandina.insights.internal.application.query.AccessLogLine;
import java.util.List;

/**
 * Adaptador local del puerto AccessLogReader: delega en AccessRecordQueryRepository, que proyecta la tabla
 * insights.access_record directo al DTO AccessLogLine.
 */
public final class JpaAccessLogReader implements AccessLogReader {

    private final AccessRecordQueryRepository queries;

    public JpaAccessLogReader(AccessRecordQueryRepository queries) {
        this.queries = queries;
    }

    @Override
    public List<AccessLogLine> entriesOf(String resource) {
        return queries.findByResource(resource);
    }
}
