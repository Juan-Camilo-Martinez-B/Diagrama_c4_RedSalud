package com.redsaludandina.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Límites entre módulos verificados por Spring Modulith (ADR-001 y ADR-005).
 *
 * Spring Modulith arma el modelo de módulos a partir del bytecode de los JAR de cada contexto: cada
 * subpaquete directo de com.redsaludandina es un módulo, su package-info declara con quién puede hablar
 * ({@code allowedDependencies}) y qué expone ({@code @NamedInterface}). {@code verify()} falla si hay ciclos
 * entre módulos, si un módulo usa el interior de otro o si usa un módulo que no declaró.
 */
class ModularityTest {

    private static final ApplicationModules MODULES = Modules.all();

    @Test
    @DisplayName("Se detectan exactamente los ocho módulos esperados")
    void detectsTheExpectedModules() {
        List<String> names = MODULES.stream().map(ApplicationModule::getIdentifier).map(Object::toString).toList();

        assertThat(names).containsExactlyInAnyOrder("shared", "identity", "scheduling", "episode",
                "prescription", "referral", "legacy", "insights");
    }

    @Test
    @DisplayName("Los módulos respetan sus dependencias declaradas, sin ciclos ni accesos internos")
    void modulesRespectTheirDeclaredBoundaries() {
        MODULES.verify();
    }
}
