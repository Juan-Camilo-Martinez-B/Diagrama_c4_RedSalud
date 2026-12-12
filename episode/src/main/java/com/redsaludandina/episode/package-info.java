/**
 * Módulo Episodio clínico: Episodios de atención, sincronización sin conexión y adjuntos.
 *
 * Sus dependencias permitidas son el mapa de contextos escrito en código: Spring Modulith falla el build
 * (ModularityTest) si el módulo usa algo que no está en esta lista o el interior de otro módulo.
 */
@ApplicationModule(
        displayName = "Episodio clínico",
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
package com.redsaludandina.episode;

import org.springframework.modulith.ApplicationModule;
