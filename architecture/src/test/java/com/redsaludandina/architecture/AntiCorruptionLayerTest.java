package com.redsaludandina.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

/**
 * La capa anticorrupción vive dentro del módulo de legado y ningún otro módulo la referencia (ADR-002).
 *
 * El módulo de legado y los demás módulos salen del modelo de Spring Modulith; solo las capas internas de
 * la ACL se nombran aquí, siempre relativas al paquete base del módulo. Reglas: el modelo del legado no
 * sale de la ACL, la ACL solo se usa desde la infraestructura de legacy, el núcleo de legacy no depende de
 * infraestructura, ningún otro módulo depende de legacy, solo el adaptador implementa LegacyHistorySource y
 * los clientes del legado no conocen el modelo canónico.
 */
class AntiCorruptionLayerTest {

    private static final ApplicationModules MODULES = Modules.all();
    private static final ApplicationModule LEGACY = Modules.named("legacy");

    private static final String LEGACY_DOMAIN = Modules.layerOf(LEGACY, "internal.domain");
    private static final String LEGACY_APPLICATION = Modules.layerOf(LEGACY, "internal.application");
    private static final String LEGACY_INFRASTRUCTURE = Modules.layerOf(LEGACY, "internal.infrastructure");
    private static final String ACL = Modules.layerOf(LEGACY, "internal.infrastructure.acl");
    private static final String ACL_ADAPTER = Modules.layerOf(LEGACY, "internal.infrastructure.acl.adapter");
    private static final String ACL_LEGACY_MODEL = Modules.layerOf(LEGACY, "internal.infrastructure.acl.model");
    private static final String ACL_CLIENTS = Modules.layerOf(LEGACY, "internal.infrastructure.acl.client");
    private static final String LEGACY_PORT =
            Modules.basePackageOf(LEGACY) + ".internal.application.port.LegacyHistorySource";

    private static final JavaClasses CLASSES = Modules.classes();

    @Test
    @DisplayName("El modelo y los clientes del legado no salen de la ACL")
    void legacyModelStaysInsideTheAcl() {
        noClasses().that().resideOutsideOfPackage(ACL)
                .should().dependOnClassesThat().resideInAnyPackage(ACL_LEGACY_MODEL, ACL_CLIENTS)
                .because("solo la capa anticorrupción conoce el modelo del legado")
                .check(CLASSES);
    }

    @Test
    @DisplayName("Nada fuera de la infraestructura de legado usa la ACL")
    void aclIsOnlyUsedFromLegacyInfrastructure() {
        noClasses().that().resideOutsideOfPackage(LEGACY_INFRASTRUCTURE)
                .should().dependOnClassesThat().resideInAPackage(ACL)
                .because("el núcleo llega al legado por puertos, no por la ACL")
                .check(CLASSES);
    }

    @Test
    @DisplayName("El dominio y la aplicación de legado no dependen de infraestructura")
    void legacyCoreDoesNotDependOnInfrastructure() {
        noClasses().that().resideInAnyPackage(LEGACY_DOMAIN, LEGACY_APPLICATION)
                .should().dependOnClassesThat().resideInAPackage(LEGACY_INFRASTRUCTURE)
                .check(CLASSES);
    }

    @Test
    @DisplayName("Ningún otro módulo depende de Legado: el historial se pide por HTTP")
    void otherModulesDoNotDependOnLegacy() {
        List<String> dependents = MODULES.stream()
                .filter(module -> !module.equals(LEGACY))
                .filter(module -> module.getDirectDependencies(MODULES).contains(LEGACY))
                .map(ApplicationModule::getDisplayName)
                .toList();

        assertThat(dependents).as("Módulos que dependen de %s", LEGACY.getDisplayName()).isEmpty();
    }

    @Test
    @DisplayName("Solo el adaptador de la ACL implementa LegacyHistorySource")
    void onlyTheAclAdapterImplementsTheLegacyPort() {
        classes().that().implement(LEGACY_PORT)
                .should().resideInAPackage(ACL_ADAPTER)
                .check(CLASSES);
    }

    @Test
    @DisplayName("La ACL no depende de otros módulos de negocio")
    void aclDoesNotDependOnOtherContexts() {
        String[] otherBusinessModules = Modules.business()
                .filter(module -> !module.equals(LEGACY))
                .map(module -> Modules.basePackageOf(module) + "..")
                .toArray(String[]::new);

        noClasses().that().resideInAPackage(ACL)
                .should().dependOnClassesThat().resideInAnyPackage(otherBusinessModules)
                .check(CLASSES);
    }

    @Test
    @DisplayName("Los clientes y el modelo del legado no conocen el modelo canónico")
    void legacyClientsDoNotKnowTheCanonicalModel() {
        noClasses().that().resideInAnyPackage(ACL_CLIENTS, ACL_LEGACY_MODEL)
                .should().dependOnClassesThat().resideInAnyPackage(LEGACY_DOMAIN, LEGACY_APPLICATION)
                .because("la traducción vive solo en el traductor y el adaptador")
                .check(CLASSES);
    }
}
