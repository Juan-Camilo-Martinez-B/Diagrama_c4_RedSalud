package com.redsaludandina.shared.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Spring Security 7 agrega además FACTOR_BEARER (el factor con que se autenticó); aquí solo importan los grupos.
 */
class CognitoGroupsConverterTest {

    @Test
    void cognitoGroupsBecomeGroupAuthorities() {
        Jwt token = Jwt.withTokenValue("t").header("alg", "RS256").subject("uuid").issuedAt(Instant.now())
                .claim("cognito:groups", List.of("especialistas", "gestores-red"))
                .claim("scope", "openid")
                .build();

        assertThat(groupAuthorities(token)).containsExactlyInAnyOrder("GROUP_especialistas", "GROUP_gestores-red");
    }

    @Test
    void aTokenWithoutGroupsHasNoAuthorities() {
        Jwt token = Jwt.withTokenValue("t").header("alg", "RS256").subject("uuid").issuedAt(Instant.now())
                .claim("username", "pac-1").build();

        assertThat(groupAuthorities(token)).isEmpty();
    }

    private static List<String> groupAuthorities(Jwt token) {
        return CognitoGroupsConverter.create().convert(token).getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith(CognitoGroupsConverter.AUTHORITY_PREFIX))
                .toList();
    }
}
