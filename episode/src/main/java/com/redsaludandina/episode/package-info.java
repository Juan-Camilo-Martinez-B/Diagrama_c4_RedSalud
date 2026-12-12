/**
 * MÃ³dulo Episodio clÃ­nico: Episodios de atenciÃ³n, sincronizaciÃ³n sin conexiÃ³n y adjuntos.
 *
 * Sus dependencias permitidas son el mapa de contextos escrito en cÃ³digo: Spring Modulith falla el build
 * (ModularityTest) si el mÃ³dulo usa algo que no estÃ¡ en esta lista o el interior de otro mÃ³dulo.
 */
@ApplicationModule(
        displayName = "Episodio clÃ­nico",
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
