/**
 * Módulo Prescripción: Fórmulas médicas y su envío a farmacia.
 *
 * Sus dependencias permitidas son el mapa de contextos escrito en código: Spring Modulith falla el build
 * (ModularityTest) si el módulo usa algo que no está en esta lista o el interior de otro módulo.
 */
@ApplicationModule(
        displayName = "Prescripción",
        allowedDependencies = {
                "shared :: domain",
                "shared :: application",
                "shared :: cqrs",
                "shared :: messaging",
                "shared :: events",
                "shared :: messaging-infrastructure",
                "shared :: outbox",
                "shared :: inbox",
                "shared :: web"
        })
package com.redsaludandina.prescription;

import org.springframework.modulith.ApplicationModule;
