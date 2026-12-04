package com.redsaludandina.shared.infrastructure.web;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Seguridad HTTP. Con {@code redsalud.security.cognito=true} toda petición exige un JWT válido de
 * Cognito; en el perfil local no hay autenticación y el usuario llega en {@link Headers#USER}.
 *
 * Cognito + JWT en el perfil aws (application-aws.properties):
 * - {@code spring.security.oauth2.resourceserver.jwt.issuer-uri} = user pool de Cognito.
 * - {@code ...jwt.jwk-set-uri} = JWKS público del pool para verificar la firma RS256.
 * El servicio es un Resource Server sin estado (STATELESS, sin sesión ni CSRF): cada petición trae su
 * Bearer token. Cognito emite el token; aquí solo se verifica.
 *
 * Autorización fina (rol + atributo) NO se hace aquí: la decide identity (AccessPolicy) vía POST
 * /api/access-checks. Spring Security solo garantiza "quién es" (autenticación).
 */
@Configuration
public class SecurityConfiguration implements WebMvcConfigurer {

    private final boolean cognito;

    public SecurityConfiguration(@Value("${redsalud.security.cognito:false}") boolean cognito) {
        this.cognito = cognito;
    }

    /**
     * Con Cognito: toda petición autenticada + validación JWT por defecto (firma, exp, iss). Sin Cognito
     * (local/pruebas): todo permitido y el usuario llega en X-User-Id.
     */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        if (cognito) {
            http.authorizeHttpRequests(requests -> requests.anyRequest().authenticated())
                    .oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()));
        } else {
            http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll());
        }
        return http.build();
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
