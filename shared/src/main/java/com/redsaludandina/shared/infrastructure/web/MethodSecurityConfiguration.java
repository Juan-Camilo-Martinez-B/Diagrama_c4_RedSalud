package com.redsaludandina.shared.infrastructure.web;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Activa los {@code @PreAuthorize} de los controladores solo con Cognito. Cada endpoint declara junto a su
 * código qué grupos lo usan (acceso grueso por grupo); en el perfil local no hay token ni grupos y las
 * anotaciones se ignoran.
 *
 * La autorización fina (rol + atributo sobre un recurso clínico) sigue en identity. Por eso las lecturas
 * clínicas usan {@code isAuthenticated()}: si un rol sin acceso clínico intenta leer, identity lo niega y la
 * denegación queda auditada (Caso §4, seguridad), en vez de cortarse aquí sin rastro.
 */
@Configuration
@ConditionalOnProperty(name = "redsalud.security.cognito", havingValue = "true")
@EnableMethodSecurity
class MethodSecurityConfiguration {
}
