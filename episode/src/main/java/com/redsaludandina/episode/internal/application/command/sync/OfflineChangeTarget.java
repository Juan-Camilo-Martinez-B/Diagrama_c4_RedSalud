package com.redsaludandina.episode.internal.application.command.sync;

import com.redsaludandina.episode.internal.application.command.AttachFileCommand;
import com.redsaludandina.episode.internal.application.command.AuthorizeEpisodeAccessCommand;
import com.redsaludandina.episode.internal.application.command.CloseTeleconsultationCommand;
import com.redsaludandina.episode.internal.application.command.OpenEpisodeCommand;
import com.redsaludandina.episode.internal.application.command.RecordCareCommand;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.Require;

/**
 * Los comandos del episodio que un cambio offline puede aplicar. La sincronización reutiliza
 * exactamente los mismos casos de uso que la API en línea, incluida la autorización por episodio: no hay
 * reglas duplicadas.
 */
public record OfflineChangeTarget(CommandHandler<OpenEpisodeCommand> open,
                                  CommandHandler<RecordCareCommand> recordCare,
                                  CommandHandler<AttachFileCommand> attachFile,
                                  CommandHandler<CloseTeleconsultationCommand> close,
                                  CommandHandler<AuthorizeEpisodeAccessCommand> authorize) {

    public OfflineChangeTarget {
        Require.notNull(open, "open");
        Require.notNull(recordCare, "recordCare");
        Require.notNull(attachFile, "attachFile");
        Require.notNull(close, "close");
        Require.notNull(authorize, "authorize");
    }
}
