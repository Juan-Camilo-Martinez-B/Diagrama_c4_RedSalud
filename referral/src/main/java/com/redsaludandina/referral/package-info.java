/**
 * Módulo Remisión: Remisiones a otros niveles de atención.
 *
 * Sus dependencias permitidas son el mapa de contextos escrito en código: Spring Modulith falla el build
 * (ModularityTest) si el módulo usa algo que no está en esta lista o el interior de otro módulo.
 */
@ApplicationModule(
        displayName = "Remisión",
        allowedDependencies = {
                "shared :: domain",
                "shared :: application",
                "shared :: cqrs",
                "shared :: messaging",
                "shared :: events",
                "shared :: messaging-infrastructure",
                "shared :: outbox",
                "shared :: inbox"
        })
package com.redsaludandina.referral;

import org.springframework.modulith.ApplicationModule;
