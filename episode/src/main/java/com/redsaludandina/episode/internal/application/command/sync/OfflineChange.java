package com.redsaludandina.episode.internal.application.command.sync;

import com.redsaludandina.episode.internal.application.command.AttachFileCommand;
import com.redsaludandina.episode.internal.application.command.AuthorizeEpisodeAccessCommand;
import com.redsaludandina.episode.internal.application.command.CloseTeleconsultationCommand;
import com.redsaludandina.episode.internal.application.command.OpenEpisodeCommand;
import com.redsaludandina.episode.internal.application.command.RecordCareCommand;
import com.redsaludandina.episode.internal.domain.sync.ItemResult;
import com.redsaludandina.shared.domain.BusinessRuleException;
import com.redsaludandina.shared.domain.ClinicalId;
import java.time.Instant;

/**
 * Un cambio hecho sin conexión en el centro rural. Cada tipo sabe qué comando del episodio lo aplica
 * (polimorfismo en vez de un {@code switch}); los cupos y las recetas firmadas NO se resuelven en el
 * borde y se rechazan para que el cliente los reintente contra el servidor (Caso §4).
 */
public sealed interface OfflineChange {

    /**
     * Aplica el cambio reutilizando el CommandHandler en línea correspondiente (patrón Command/Visitor
     * simplificado mediante sealed interface). Los que modifican un episodio exigen antes que el usuario del
     * lote tenga acceso a él.
     */
    void applyTo(OfflineChangeTarget target, BatchOrigin origin);

    record OpenEpisode(String episodeId, String patientId, String slotId) implements OfflineChange {
        @Override
        public void applyTo(OfflineChangeTarget target, BatchOrigin origin) {
            target.open().handle(new OpenEpisodeCommand(ClinicalId.of(episodeId), patientId,
                    ClinicalId.ofNullable(slotId), origin.centerId()));
        }

        @Override
        public String toString() {
            return CanonicalText.join("OPEN_EPISODE", CanonicalText.field(episodeId), CanonicalText.field(patientId),
                    CanonicalText.field(slotId));
        }
    }

    record RecordCare(String episodeId, String field, String text, Instant stampedAt) implements OfflineChange {
        @Override
        public void applyTo(OfflineChangeTarget target, BatchOrigin origin) {
            authorize(target, origin, episodeId);
            target.recordCare().handle(new RecordCareCommand(ClinicalId.of(episodeId), field, text, origin.centerId(),
                    stampedAt));
        }

        @Override
        public String toString() {
            return CanonicalText.join("RECORD_CARE", CanonicalText.field(episodeId), CanonicalText.field(field),
                    CanonicalText.field(text), stampedAt == null ? "" : stampedAt.toString());
        }
    }

    record AttachFile(String episodeId, String attachmentId, String type, String storageKey, String sha256)
            implements OfflineChange {
        @Override
        public void applyTo(OfflineChangeTarget target, BatchOrigin origin) {
            authorize(target, origin, episodeId);
            target.attachFile().handle(new AttachFileCommand(ClinicalId.of(episodeId), ClinicalId.of(attachmentId),
                    type, storageKey, sha256));
        }

        @Override
        public String toString() {
            return CanonicalText.join("ATTACH_FILE", CanonicalText.field(episodeId), CanonicalText.field(attachmentId),
                    CanonicalText.field(type), CanonicalText.field(storageKey), CanonicalText.field(sha256));
        }
    }

    record CloseTeleconsultation(String episodeId) implements OfflineChange {
        @Override
        public void applyTo(OfflineChangeTarget target, BatchOrigin origin) {
            authorize(target, origin, episodeId);
            target.close().handle(new CloseTeleconsultationCommand(ClinicalId.of(episodeId)));
        }

        @Override
        public String toString() {
            return CanonicalText.join("CLOSE_TELECONSULTATION", CanonicalText.field(episodeId));
        }
    }

    record BookSlot(String slotId, String bookingId, String patientId) implements OfflineChange {
        @Override
        public void applyTo(OfflineChangeTarget target, BatchOrigin origin) {
            throw requiresServer();
        }

        @Override
        public String toString() {
            return CanonicalText.join("BOOK_SLOT", CanonicalText.field(slotId), CanonicalText.field(bookingId),
                    CanonicalText.field(patientId));
        }
    }

    record SignPrescription(String prescriptionId) implements OfflineChange {
        @Override
        public void applyTo(OfflineChangeTarget target, BatchOrigin origin) {
            throw requiresServer();
        }

        @Override
        public String toString() {
            return CanonicalText.join("SIGN_PRESCRIPTION", CanonicalText.field(prescriptionId));
        }
    }

    private static void authorize(OfflineChangeTarget target, BatchOrigin origin, String episodeId) {
        target.authorize().handle(new AuthorizeEpisodeAccessCommand(ClinicalId.of(episodeId), origin.userId()));
    }

    /**
     * REQUIRES_SERVER: cupos (lock pesimista en scheduling) y firmas de receta no admiten fusión offline.
     */
    private static BusinessRuleException requiresServer() {
        return new BusinessRuleException(ItemResult.REQUIRES_SERVER,
                "Cupos y recetas firmadas no se resuelven en el borde: reintente contra el servidor");
    }
}
