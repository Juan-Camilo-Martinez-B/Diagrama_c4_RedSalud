package com.redsaludandina.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.function.Executable;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.NamedInterface;

/**
 * CQRS y arquitectura hexagonal DENTRO de cada módulo.
 *
 * Los límites ENTRE módulos los verifica Spring Modulith (ModularityTest y ModuleImportsTest). Aquí se
 * revisan las capas de cada módulo, y cada regla se genera por módulo a partir del modelo de Spring
 * Modulith: el reporte dice qué módulo rompió la regla y ningún paquete está escrito a mano.
 * - CQRS: los comandos devuelven void; las consultas no tocan dominio, repositorios, outbox ni UnitOfWork.
 * - Hexagonal/Clean: dominio sin Spring/JPA; aplicación sin frameworks ni infraestructura; la API REST no
 *   ve el interior; las entidades JPA viven en infraestructura.
 * - Las interfaces con nombre (contratos publicados) no dejan ver el interior de su módulo.
 */
class CqrsAndHexagonalTest {

    private static final JavaClasses CLASSES = Modules.classes();

    private static final String PACKAGE_INFO = "package-info";

    @Test
    @DisplayName("Los comandos no devuelven datos")
    void commandHandlersReturnNothing() {
        methods().that().areDeclaredInClassesThat().implement(CommandHandler.class).and().haveName("handle")
                .should().haveRawReturnType(void.class)
                .check(CLASSES);
    }

    @Test
    @DisplayName("Las consultas no tocan el lado de escritura de ningún módulo")
    void queriesDoNotTouchTheWriteSide() {
        noClasses().that().implement(QueryHandler.class)
                .should().dependOnClassesThat().resideInAnyPackage(Modules.layerInEveryBusinessModule("internal.domain"))
                .orShould().dependOnClassesThat().resideInAnyPackage(
                        Modules.layerInEveryBusinessModule("internal.application.command"))
                .orShould().dependOnClassesThat().resideInAPackage(Modules.BASE_PACKAGE + ".shared.application.messaging..")
                .orShould().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                .orShould().dependOnClassesThat().haveSimpleName("UnitOfWork")
                .check(CLASSES);
    }

    @TestFactory
    @DisplayName("Los modelos de lectura no dependen del dominio")
    Stream<DynamicTest> readModelsDoNotDependOnTheDomain() {
        return forEachBusinessModule(module -> () -> noClasses()
                .that().resideInAPackage(Modules.layerOf(module, "internal.application.query"))
                .should().dependOnClassesThat().resideInAPackage(Modules.layerOf(module, "internal.domain"))
                .allowEmptyShould(true)
                .check(CLASSES));
    }

    @TestFactory
    @DisplayName("El dominio es puro: ni Spring, ni JPA, ni otras capas")
    Stream<DynamicTest> domainIsPure() {
        return forEachModule(module -> () -> noClasses()
                .that().resideInAPackage(Modules.anywhereIn(module, "domain"))
                .and().doNotHaveSimpleName(PACKAGE_INFO)
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..",
                        "..application..", "..infrastructure..")
                .allowEmptyShould(true)
                .check(CLASSES));
    }

    @TestFactory
    @DisplayName("La aplicación no depende de frameworks ni de infraestructura")
    Stream<DynamicTest> applicationIsFrameworkFree() {
        return forEachModule(module -> () -> noClasses()
                .that().resideInAPackage(Modules.anywhereIn(module, "application"))
                .and().doNotHaveSimpleName(PACKAGE_INFO)
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..",
                        "..infrastructure..")
                .allowEmptyShould(true)
                .check(CLASSES));
    }

    @TestFactory
    @DisplayName("La API REST de cada módulo no ve su dominio ni su infraestructura")
    Stream<DynamicTest> apiDoesNotSeeTheInside() {
        return forEachBusinessModule(module -> () -> noClasses()
                .that().resideInAPackage(Modules.basePackageOf(module) + ".api")
                .should().dependOnClassesThat().resideInAnyPackage(Modules.layerOf(module, "internal.domain"),
                        Modules.layerOf(module, "internal.infrastructure"))
                .check(CLASSES));
    }

    @TestFactory
    @DisplayName("Las entidades JPA de cada módulo viven en su infraestructura")
    Stream<DynamicTest> jpaEntitiesLiveInInfrastructure() {
        return forEachModule(module -> () -> classes()
                .that().resideInAPackage(Modules.basePackageOf(module) + "..")
                .and().areAnnotatedWith("jakarta.persistence.Entity")
                .should().resideInAPackage(Modules.anywhereIn(module, "infrastructure"))
                .allowEmptyShould(true)
                .check(CLASSES));
    }

    @TestFactory
    @DisplayName("Las interfaces con nombre no dejan ver el interior de su módulo")
    Stream<DynamicTest> namedInterfacesStayOnTheSurface() {
        return forEachModule(module -> () -> assertThat(internalTypesLeakedBy(module))
                .as("Tipos internos de %s usados por sus interfaces con nombre", module.getDisplayName())
                .isEmpty());
    }

    /**
     * Tipos internos (no expuestos) del módulo de los que depende alguna clase de sus interfaces con
     * nombre. Si un contrato usa un tipo interno, quien consuma el contrato termina acoplado al interior.
     */
    private static List<String> internalTypesLeakedBy(ApplicationModule module) {
        return module.getNamedInterfaces().stream()
                .filter(NamedInterface::isNamed)
                .flatMap(NamedInterface::asJavaClasses)
                .flatMap(type -> type.getDirectDependenciesFromSelf().stream())
                .map(dependency -> dependency.getTargetClass().getBaseComponentType())
                .filter(target -> module.contains(target) && !module.isExposed(target))
                .map(JavaClass::getName)
                .distinct()
                .toList();
    }

    private static Stream<DynamicTest> forEachModule(Function<ApplicationModule, Executable> rule) {
        return Modules.all().stream().map(module -> dynamicTest(module.getDisplayName(), rule.apply(module)));
    }

    private static Stream<DynamicTest> forEachBusinessModule(Function<ApplicationModule, Executable> rule) {
        return Modules.business().map(module -> dynamicTest(module.getDisplayName(), rule.apply(module)));
    }
}
