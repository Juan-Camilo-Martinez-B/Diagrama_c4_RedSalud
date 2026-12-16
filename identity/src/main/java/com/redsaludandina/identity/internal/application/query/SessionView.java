package com.redsaludandina.identity.internal.application.query;

/**
 * Tokens de una sesión.
 *
 * @param refreshToken {@code null} al renovar: sigue valiendo el anterior
 * @param expiresIn    segundos de vida del access token
 */
public record SessionView(String accessToken, String refreshToken, String tokenType, int expiresIn) {

    @Override
    public String toString() {
        return "SessionView[tokens ocultos]";
    }
}
