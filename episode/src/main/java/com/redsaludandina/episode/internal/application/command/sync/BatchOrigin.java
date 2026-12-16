package com.redsaludandina.episode.internal.application.command.sync;

import com.redsaludandina.shared.domain.Require;

/**
 * De dónde viene un lote: el centro que sella los cambios y el usuario autenticado que lo envía. Cada
 * cambio sobre un episodio se autoriza con ese usuario, igual que en línea.
 */
public record BatchOrigin(String centerId, String userId) {

    public BatchOrigin {
        centerId = Require.text(centerId, "centerId");
        userId = Require.text(userId, "userId");
    }
}
