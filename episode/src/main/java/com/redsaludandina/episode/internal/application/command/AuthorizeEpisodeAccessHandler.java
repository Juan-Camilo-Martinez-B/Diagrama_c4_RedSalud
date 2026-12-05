package com.redsaludandina.episode.internal.application.command;

import com.redsaludandina.episode.internal.domain.model.Episode;
import com.redsaludandina.identity.api.client.AccessChecker;
import com.redsaludandina.identity.api.client.AccessRequest;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.Require;

/**
 * Pide a Identidad (OHS) que autorice el acceso con los atributos del episodio: paciente y centro. Se
 * ejecuta fuera de cualquier transacción del episodio para que una negación quede registrada.
 */
public final class AuthorizeEpisodeAccessHandler implements CommandHandler<AuthorizeEpisodeAccessCommand> {

    private final EpisodeUpdater updater;
    private final AccessChecker accessChecker;

    public AuthorizeEpisodeAccessHandler(EpisodeUpdater updater, AccessChecker accessChecker) {
        this.updater = Require.notNull(updater, "updater");
        this.accessChecker = Require.notNull(accessChecker, "accessChecker");
    }

    /**
     * Lee el episodio (para conocer paciente y centro) y pregunta a identity. Un 403 se convierte en
     * ForbiddenAccessException y corta el flujo antes de cualquier lectura.
     */
    @Override
    public void handle(AuthorizeEpisodeAccessCommand command) {
        Episode episode = updater.read(command.episodeId());
        accessChecker.check(new AccessRequest(command.userId(), episode.resource(), episode.patientId(),
                episode.centerId(), null));
    }
}
