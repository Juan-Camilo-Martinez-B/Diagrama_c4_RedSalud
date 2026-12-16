package com.redsaludandina.episode.api;

import com.redsaludandina.episode.internal.application.command.AttachFileCommand;
import com.redsaludandina.episode.internal.application.command.AuthorizeEpisodeAccessCommand;
import com.redsaludandina.episode.internal.application.command.CloseTeleconsultationCommand;
import com.redsaludandina.episode.internal.application.command.OpenEpisodeCommand;
import com.redsaludandina.episode.internal.application.command.RecordCareCommand;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.ClinicalId;
import com.redsaludandina.shared.infrastructure.web.AuthenticatedUser;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lado de escritura del episodio en línea: cada endpoint despacha un comando y responde 204.
 *
 * CQRS lado comando. Los handlers se inyectan por su interfaz genérica CommandHandler<...> (los crea
 * EpisodeConfiguration). La API solo conoce la capa de aplicación; ArchUnit le prohíbe ver dominio o
 * infraestructura. Los ids (ULID) los genera el cliente. Modificar un episodio existente exige, además del
 * grupo, que identity autorice el acceso a ESE episodio; la negación responde 403 y queda auditada.
 */
@RestController
@RequestMapping("/episodes")
public class EpisodeCommandController {

    private final CommandHandler<OpenEpisodeCommand> openEpisode;
    private final CommandHandler<RecordCareCommand> recordCare;
    private final CommandHandler<AttachFileCommand> attachFile;
    private final CommandHandler<CloseTeleconsultationCommand> closeTeleconsultation;
    private final CommandHandler<AuthorizeEpisodeAccessCommand> authorizeAccess;

    public EpisodeCommandController(CommandHandler<OpenEpisodeCommand> openEpisode,
                                    CommandHandler<RecordCareCommand> recordCare,
                                    CommandHandler<AttachFileCommand> attachFile,
                                    CommandHandler<CloseTeleconsultationCommand> closeTeleconsultation,
                                    CommandHandler<AuthorizeEpisodeAccessCommand> authorizeAccess) {
        this.openEpisode = openEpisode;
        this.recordCare = recordCare;
        this.attachFile = attachFile;
        this.closeTeleconsultation = closeTeleconsultation;
        this.authorizeAccess = authorizeAccess;
    }

    record OpenEpisodeRequest(String episodeId, String patientId, String slotId, String centerId) {
    }

    record RecordCareRequest(String text, String centerId, Instant stampedAt) {
    }

    record AttachFileRequest(String attachmentId, String type, String storageKey, String sha256) {
    }

    /**
     * POST /episodes → OpenEpisodeHandler (idempotente por ULID).
     */
    @PreAuthorize("hasAnyAuthority('GROUP_medicos-rurales')")
    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void open(@RequestBody OpenEpisodeRequest request) {
        openEpisode.handle(new OpenEpisodeCommand(ClinicalId.of(request.episodeId()), request.patientId(),
                ClinicalId.ofNullable(request.slotId()), request.centerId()));
    }

    /**
     * PUT /episodes/{id}/care/{field} → RecordCareHandler (last-writer-wins por sello de centro).
     */
    @PreAuthorize("hasAnyAuthority('GROUP_medicos-rurales', 'GROUP_especialistas')")
    @PutMapping("/{episodeId}/care/{field}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void recordCare(@PathVariable String episodeId, @PathVariable String field, @RequestBody RecordCareRequest request,
                    @AuthenticatedUser String userId) {
        requireAccess(episodeId, userId);
        recordCare.handle(new RecordCareCommand(ClinicalId.of(episodeId), field, request.text(), request.centerId(),
                request.stampedAt()));
    }

    /**
     * POST /episodes/{id}/attachments → AttachFileHandler (el archivo ya está en S3; aquí solo se asocia).
     */
    @PreAuthorize("hasAnyAuthority('GROUP_medicos-rurales')")
    @PostMapping("/{episodeId}/attachments")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void attach(@PathVariable String episodeId, @RequestBody AttachFileRequest request,
                @AuthenticatedUser String userId) {
        requireAccess(episodeId, userId);
        attachFile.handle(new AttachFileCommand(ClinicalId.of(episodeId), ClinicalId.of(request.attachmentId()),
                request.type(), request.storageKey(), request.sha256()));
    }

    /**
     * POST /episodes/{id}/closure → CloseTeleconsultationHandler → evento PatientAttended.
     */
    @PreAuthorize("hasAnyAuthority('GROUP_medicos-rurales', 'GROUP_especialistas')")
    @PostMapping("/{episodeId}/closure")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void close(@PathVariable String episodeId, @AuthenticatedUser String userId) {
        requireAccess(episodeId, userId);
        closeTeleconsultation.handle(new CloseTeleconsultationCommand(ClinicalId.of(episodeId)));
    }

    private void requireAccess(String episodeId, String userId) {
        authorizeAccess.handle(new AuthorizeEpisodeAccessCommand(ClinicalId.of(episodeId), userId));
    }
}
