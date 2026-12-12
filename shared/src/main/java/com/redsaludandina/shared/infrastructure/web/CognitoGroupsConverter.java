package com.redsaludandina.shared.infrastructure.web;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

/**
 * Convierte los grupos de Cognito del access token ({@code cognito:groups}) en autoridades {@code GROUP_<grupo>}
 * para los {@code @PreAuthorize}. Los scopes OAuth no se usan para autorizar.
 */
public final class CognitoGroupsConverter {

    static final String GROUPS_CLAIM = "cognito:groups";
    static final String AUTHORITY_PREFIX = "GROUP_";

    private CognitoGroupsConverter() {
    }

    public static JwtAuthenticationConverter create() {
        JwtGrantedAuthoritiesConverter groups = new JwtGrantedAuthoritiesConverter();
        groups.setAuthoritiesClaimName(GROUPS_CLAIM);
        groups.setAuthorityPrefix(AUTHORITY_PREFIX);
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(groups);
        return converter;
    }
}
