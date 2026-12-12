package com.redsaludandina.shared.infrastructure.web;

import java.util.Objects;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Reglas propias de Cognito que la validación estándar (firma, emisor, expiración) no cubre.
 *
 * - {@code token_use=access}: solo se aceptan access tokens. El ID token también está firmado por el mismo
 *   pool, pero sirve para describir al usuario ante el cliente, no para autorizar llamadas a la API.
 * - {@code client_id}: el access token de Cognito no trae {@code aud}; el cliente que lo pidió va en
 *   {@code client_id}. Exigirlo evita aceptar tokens emitidos para otra aplicación del mismo pool.
 */
public final class CognitoAccessTokenValidator implements OAuth2TokenValidator<Jwt> {

    static final String TOKEN_USE = "token_use";
    static final String CLIENT_ID = "client_id";

    private final String expectedClientId;

    public CognitoAccessTokenValidator(String expectedClientId) {
        this.expectedClientId = Objects.requireNonNull(expectedClientId, "expectedClientId");
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        if (!"access".equals(token.getClaimAsString(TOKEN_USE))) {
            return failure("El token no es un access token de Cognito");
        }
        if (!expectedClientId.equals(token.getClaimAsString(CLIENT_ID))) {
            return failure("El token fue emitido para otro cliente de aplicación");
        }
        return OAuth2TokenValidatorResult.success();
    }

    private static OAuth2TokenValidatorResult failure(String description) {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, description, null));
    }
}
