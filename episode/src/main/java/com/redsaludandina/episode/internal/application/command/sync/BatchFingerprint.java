package com.redsaludandina.episode.internal.application.command.sync;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Huella SHA-256 del lote. Usa el {@code toString} canónico de cada cambio, ordenado por agregado y
 * secuencia, para que el mismo lote produzca la misma huella en cualquier instancia.
 *
 * HASH (ADR-003): la huella se guarda en episode.sync_receipt junto a la Idempotency-Key. Si llega la misma
 * clave con otra huella → IdempotencyKeyReusedException (422). Pasos:
 * - Ordenar los cambios (agregado, secuencia, changeId) para que el orden de llegada no importe.
 * - Serializar cada cambio con su toString canónico (CanonicalText), nunca con el de Object.
 * - Calcular SHA-256 sobre el texto UTF-8 y codificarlo en hexadecimal (64 caracteres).
 * SHA-256 se usa como resumen de integridad (no como contraseña): no necesita sal. Probado en
 * BatchFingerprintTest. Lo invoca SyncOfflineBatchHandler.
 */
final class BatchFingerprint {

    private static final Comparator<OfflineItem> CANONICAL_ORDER = Comparator
            .comparing(OfflineItem::aggregateId, Comparator.nullsFirst(String::compareTo))
            .thenComparingLong(OfflineItem::sequence)
            .thenComparing(OfflineItem::changeId, Comparator.nullsFirst(String::compareTo));

    private BatchFingerprint() {
    }

    /**
     * Huella del lote: SHA-256(centro + "\n" + cambios canónicos ordenados).
     */
    static String of(String centerId, List<OfflineItem> items) {
        return sha256(canonical(centerId, items));
    }

    private static String canonical(String centerId, List<OfflineItem> items) {
        String body = items.stream().sorted(CANONICAL_ORDER).map(OfflineItem::toString).collect(Collectors.joining("\n"));
        return centerId + "\n" + body;
    }

    /**
     * MessageDigest SHA-256 de la JDK → HexFormat en minúsculas.
     */
    private static String sha256(String canonical) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 no disponible", impossible);
        }
    }
}
