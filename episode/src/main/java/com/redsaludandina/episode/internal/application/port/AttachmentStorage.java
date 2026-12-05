package com.redsaludandina.episode.internal.application.port;

import com.redsaludandina.episode.internal.application.query.DownloadLink;
import com.redsaludandina.episode.internal.application.query.UploadLink;
import com.redsaludandina.shared.domain.ClinicalId;

/**
 * Almacén de adjuntos (S3 con KMS, puerto de salida). El servidor decide la clave de cada adjunto y
 * entrega URL prefirmadas: el archivo viaja directo entre el dispositivo y S3.
 *
 * Implementación: S3AttachmentStorage. Lo usan AttachFileHandler, GetAttachmentUploadLinkHandler y
 * GetAttachmentDownloadLinkHandler.
 */
public interface AttachmentStorage {

    String keyFor(ClinicalId episodeId, ClinicalId attachmentId);

    UploadLink presignUpload(ClinicalId episodeId, ClinicalId attachmentId, String sha256);

    DownloadLink presignDownload(String storageKey);
}
