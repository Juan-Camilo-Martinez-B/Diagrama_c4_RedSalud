package com.redsaludandina.episode.internal.application.command;

import com.redsaludandina.episode.internal.application.port.AttachmentStorage;
import com.redsaludandina.episode.internal.domain.model.Attachment;
import com.redsaludandina.episode.internal.domain.model.AttachmentType;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.Require;

/**
 * Adjunta el archivo solo si su clave es la que el servidor asignó (nadie apunta a objetos ajenos).
 *
 * Interactúa con AttachmentStorage (S3AttachmentStorage.keyFor) y con EpisodeUpdater → Episode.attach.
 * Seguridad: la clave S3 la decide el servidor ("episodes/{ep}/attachments/{att}"), así un cliente no puede
 * asociar un objeto de otro episodio.
 */
public final class AttachFileHandler implements CommandHandler<AttachFileCommand> {

    private final EpisodeUpdater updater;
    private final AttachmentStorage storage;

    public AttachFileHandler(EpisodeUpdater updater, AttachmentStorage storage) {
        this.updater = Require.notNull(updater, "updater");
        this.storage = Require.notNull(storage, "storage");
    }

    @Override
    public void handle(AttachFileCommand command) {
        String expectedKey = storage.keyFor(command.episodeId(), Require.notNull(command.attachmentId(), "attachmentId"));
        if (!expectedKey.equals(command.storageKey())) {
            throw new IllegalArgumentException("La clave del adjunto debe ser " + expectedKey);
        }
        Attachment attachment = new Attachment(command.attachmentId(), AttachmentType.parse(command.type()),
                expectedKey, command.sha256());
        updater.update(command.episodeId(), episode -> episode.attach(attachment));
    }
}
