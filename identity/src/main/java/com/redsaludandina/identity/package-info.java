/**
 * Módulo Identidad y acceso: Profesionales, roles y autorización de acceso a datos clínicos. Publica el contrato "client" para que otros módulos pidan autorización.
 *
 * Sus dependencias permitidas son el mapa de contextos escrito en código: Spring Modulith falla el build
 * (ModularityTest) si el módulo usa algo que no está en esta lista o el interior de otro módulo.
 */
@ApplicationModule(
        displayName = "Identidad y acceso",
        allowedDependencies = {
                "shared :: domain",
                "shared :: application",
                "shared :: cqrs",
                "shared :: messaging",
                "shared :: events",
                "shared :: messaging-infrastructure",
                "shared :: outbox",
                "shared :: web"
        })
package com.redsaludandina.identity;

import org.springframework.modulith.ApplicationModule;
