package com.redsaludandina.shared.infrastructure.web;

import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Access token ya verificado de la petición en curso, para reenviarlo en llamadas internas (por ejemplo a
 * identity). Solo devuelve tokens que Spring Security validó; nunca lee el encabezado sin verificar.
 */
public final class BearerTokens {

    private BearerTokens() {
    }

    /**
     * Valor del JWT de la petición actual, o vacío si no hay autenticación por token (perfil local).
     */
    public static Optional<String> current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication instanceof JwtAuthenticationToken token
                ? Optional.of(token.getToken().getTokenValue())
                : Optional.empty();
    }
}
