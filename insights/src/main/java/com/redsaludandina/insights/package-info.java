/**
 * Módulo Analítica y auditoría: Solo consume eventos: tableros de analítica y registro de auditoría.
 *
 * Sus dependencias permitidas son el mapa de contextos escrito en código: Spring Modulith falla el build
 * (ModularityTest) si el módulo usa algo que no está en esta lista o el interior de otro módulo.
 */
@ApplicationModule(
        displayName = "Analítica y auditoría",
        allowedDependencies = {
                "shared :: domain",
                "shared :: application",
                "shared :: cqrs",
                "shared :: messaging",
                "shared :: events",
                "shared :: inbox"
        })
package com.redsaludandina.insights;

import org.springframework.modulith.ApplicationModule;
