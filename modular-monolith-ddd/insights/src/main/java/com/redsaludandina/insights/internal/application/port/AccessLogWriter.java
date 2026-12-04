package com.redsaludandina.insights.internal.application.port;

import com.redsaludandina.insights.internal.domain.audit.AccessRecord;

/**
 * Evidencia append-only de accesos (puerto de salida): en AWS, S3 Object Lock en modo compliance.
 *
 * Implementaciones: JpaAccessLogWriter (local, tabla insights.access_record solo insert) y
 * S3ObjectLockAccessLog (aws). Se elige con redsalud.audit.type.
 */
public interface AccessLogWriter {

    /** {@code false} si ya existía un registro con ese id (entrega repetida del mismo evento). */
    boolean appendIfAbsent(AccessRecord accessRecord);
}
