/**
 * Módulo Historial del legado: Historial del sistema anterior detrás de una capa anticorrupción (ADR-002).
 *
 * Sus dependencias permitidas son el mapa de contextos escrito en código: Spring Modulith falla el build
 * (ModularityTest) si el módulo usa algo que no está en esta lista o el interior de otro módulo.
 */
@ApplicationModule(
        displayName = "Historial del legado",
        allowedDependencies = {
                "shared :: domain",
                "shared :: application",
                "shared :: cqrs",
                "shared :: messaging",
                "shared :: events",
                "shared :: messaging-infrastructure",
                "shared :: outbox",
                "shared :: web",
                "identity :: client"
        })
package com.redsaludandina.legacy;

import org.springframework.modulith.ApplicationModule;
