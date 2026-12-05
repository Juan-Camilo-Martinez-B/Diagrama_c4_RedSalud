package com.redsaludandina.episode.internal.application.query;

import com.redsaludandina.episode.internal.application.port.AttachmentStorage;
import com.redsaludandina.episode.internal.application.port.EpisodeReadModel;
import com.redsaludandina.shared.application.ResourceNotFoundException;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import com.redsaludandina.shared.domain.Require;

/**
 * Consulta pura: busca la clave S3 del adjunto en el modelo de lectura y firma una URL de descarga. La
 * auditoría ya la hizo RecordEpisodeReadHandler.
 */
public final class GetAttachmentDownloadLinkHandler implements QueryHandler<GetAttachmentDownloadLinkQuery, DownloadLink> {

    private final EpisodeReadModel readModel;
    private final AttachmentStorage storage;

    public GetAttachmentDownloadLinkHandler(EpisodeReadModel readModel, AttachmentStorage storage) {
        this.readModel = Require.notNull(readModel, "readModel");
        this.storage = Require.notNull(storage, "storage");
    }

    @Override
    public DownloadLink handle(GetAttachmentDownloadLinkQuery query) {
        String storageKey = readModel.attachmentStorageKey(query.episodeId(), query.attachmentId())
                .orElseThrow(() -> new ResourceNotFoundException("el adjunto " + query.attachmentId()));
        return storage.presignDownload(storageKey);
    }
}
