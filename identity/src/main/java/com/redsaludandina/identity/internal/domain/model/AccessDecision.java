package com.redsaludandina.identity.internal.domain.model;

import com.redsaludandina.shared.domain.Require;

/**
 * Resultado de la política de acceso, siempre con su razón (para auditar la negación).
 *
 * La razón viaja hasta el ProblemDetail del 403 y hasta el evento AccessDenied.
 */
public record AccessDecision(boolean allowed, String reason) {

    public AccessDecision {
        reason = Require.text(reason, "reason");
    }

    public static AccessDecision allow(String reason) {
        return new AccessDecision(true, reason);
    }

    public static AccessDecision deny(String reason) {
        return new AccessDecision(false, reason);
    }
}
