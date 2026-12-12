package com.redsaludandina.shared.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Reglas propias de Cognito: solo access tokens y solo del cliente de aplicación configurado.
 */
class CognitoAccessTokenValidatorTest {

    private final CognitoAccessTokenValidator validator = new CognitoAccessTokenValidator("api-client");

    @Test
    void anAccessTokenOfTheExpectedClientIsAccepted() {
        assertThat(validator.validate(token("access", "api-client")).hasErrors()).isFalse();
    }

    @Test
    void anIdTokenIsRejected() {
        OAuth2TokenValidatorResult result = validator.validate(token("id", "api-client"));

        assertThat(result.hasErrors()).isTrue();
        assertThat(result.getErrors()).anySatisfy(error -> assertThat(error.getDescription()).contains("access token"));
    }

    @Test
    void aTokenOfAnotherClientIsRejected() {
        OAuth2TokenValidatorResult result = validator.validate(token("access", "other-client"));

        assertThat(result.hasErrors()).isTrue();
        assertThat(result.getErrors()).anySatisfy(error -> assertThat(error.getDescription()).contains("otro cliente"));
    }

    @Test
    void aTokenWithoutTheClaimsIsRejected() {
        Jwt bare = Jwt.withTokenValue("t").header("alg", "RS256").subject("x").issuedAt(Instant.now()).build();

        assertThat(validator.validate(bare).hasErrors()).isTrue();
    }

    @Test
    void theResolverIgnoresTheSubjectWhenTheUsernameIsMissing() {
        Jwt withoutUsername = Jwt.withTokenValue("t").header("alg", "RS256").subject("uuid").build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(withoutUsername));
        try {
            AuthenticatedUserResolver resolver = new AuthenticatedUserResolver(false);
            assertThatThrownBy(() -> resolver.resolveArgument(null, null, null, null))
                    .isInstanceOf(UnauthenticatedException.class);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private static Jwt token(String tokenUse, String clientId) {
        return Jwt.withTokenValue("t")
                .header("alg", "RS256")
                .subject("6f1c2d3e-0000-4000-8000-000000000001")
                .claim("token_use", tokenUse)
                .claim("client_id", clientId)
                .claim("username", "med-1")
                .issuedAt(Instant.now())
                .build();
    }
}
