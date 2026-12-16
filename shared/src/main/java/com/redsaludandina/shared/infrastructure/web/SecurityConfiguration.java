package com.redsaludandina.shared.infrastructure.web;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Seguridad HTTP. Con {@code redsalud.security.cognito=true} toda petición exige un JWT válido de
 * Cognito; en el perfil local no hay autenticación y el usuario llega en {@link Headers#USER}.
 *
 * Cognito + JWT en los perfiles aurora y aws:
 * - {@code spring.security.oauth2.resourceserver.jwt.issuer-uri} = user pool de Cognito.
 * - {@code ...jwt.jwk-set-uri} = JWKS público del pool para verificar la firma RS256.
 * - {@code redsalud.security.cognito-client-id} = cliente de aplicación cuyos tokens se aceptan.
 * {@code /actuator/health} queda público: lo consultan el ALB y el health check de la tarea, sin token.
 * Los grupos del token ({@code cognito:groups}) se vuelven autoridades {@code GROUP_<grupo>} y cada endpoint
 * declara con {@code @PreAuthorize} qué grupos lo usan (ver MethodSecurityConfiguration).
 * El servicio es un Resource Server sin estado (STATELESS, sin sesión ni CSRF): cada petición trae su
 * Bearer token. Cognito emite el token; aquí solo se verifica.
 *
 * Autorización fina (rol + atributo) NO se hace aquí: la decide identity (AccessPolicy) vía POST
 * /api/access-checks. Spring Security solo garantiza "quién es" (autenticación).
 */
@Configuration
public class SecurityConfiguration implements WebMvcConfigurer {

    /** Registro e inicio de sesión: se usan antes de tener un token. */
    private static final String ACCOUNTS = "/auth/";

    private final boolean cognito;

    public SecurityConfiguration(@Value("${redsalud.security.cognito:false}") boolean cognito) {
        this.cognito = cognito;
    }

    /**
     * Con Cognito: toda petición autenticada y con grupo, salvo las cuentas ({@code POST /auth/**}) + validación JWT por defecto (firma, exp, iss). Sin Cognito
     * (local/pruebas): todo permitido y el usuario llega en X-User-Id.
     */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        if (cognito) {
            http.authorizeHttpRequests(requests -> requests
                            .requestMatchers("/actuator/health", "/actuator/health/**", "/error").permitAll()
                            .requestMatchers(HttpMethod.POST, ACCOUNTS + "**").permitAll()
                            .anyRequest().access((user, request) -> new AuthorizationDecision(hasGroup(user.get()))))
                    .oauth2ResourceServer(server -> server.bearerTokenResolver(ignoringAccounts()).jwt(jwt -> jwt.jwtAuthenticationConverter(CognitoGroupsConverter.create())));
        } else {
            http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll());
        }
        return http.build();
    }

    /**
     * Cualquiera puede crear una cuenta en el pool sin pasar por la API. Una así no tiene grupo, y sin grupo no
     * entra a ningún endpoint, aunque su nombre coincida con el de un perfil de identity.
     */
    private static boolean hasGroup(Authentication user) {
        return user.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> authority.startsWith(CognitoGroupsConverter.AUTHORITY_PREFIX));
    }

    /** Un access token vencido no debe impedir renovar la sesión ni volver a iniciarla. */
    private static BearerTokenResolver ignoringAccounts() {
        DefaultBearerTokenResolver header = new DefaultBearerTokenResolver();
        return request -> request.getRequestURI().startsWith(ACCOUNTS) ? null : header.resolve(request);
    }

    /**
     * Decodificador de Cognito: firma RS256 contra el JWKS del pool, emisor y vigencia (validación estándar)
     * más {@link CognitoAccessTokenValidator} (access token del cliente esperado). Sin client id configurado
     * la aplicación no arranca, para no aceptar tokens de cualquier cliente del pool.
     */
    @Bean
    @ConditionalOnProperty(name = "redsalud.security.cognito", havingValue = "true")
    JwtDecoder cognitoJwtDecoder(@Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer,
                                 @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri,
                                 @Value("${redsalud.security.cognito-client-id:}") String clientId) {
        if (clientId.isBlank()) {
            throw new IllegalStateException("Falta redsalud.security.cognito-client-id con Cognito activo");
        }
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer),
                new CognitoAccessTokenValidator(clientId)));
        return decoder;
    }

    /**
     * Registra el resolver de @AuthenticatedUser; solo acepta el encabezado local cuando Cognito está
     * apagado.
     */
    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new AuthenticatedUserResolver(!cognito));
    }
}
