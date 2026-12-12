package com.redsaludandina.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * CQRS, hexagonal y frontera de cada servicio: la API no ve el dominio ni la infraestructura.
 *
 * Pruebas de ARQUITECTURA con ArchUnit (fitness functions). Leen los JAR ya compilados de los siete
 * servicios y fallan el build si se rompe una decisión de diseño:
 * - CQRS: los comandos devuelven void; las consultas no tocan dominio, repositorios, outbox ni UnitOfWork.
 * - Hexagonal/Clean: dominio sin Spring/JPA; aplicación sin frameworks ni infraestructura; la API no ve el
 *   interior; las entidades JPA viven en infraestructura.
 * - Límites de servicio (ADR-001): un servicio solo puede usar de otro el contrato identity.api.client.
 * - Sin ciclos entre módulos.
 */
class CqrsAndHexagonalTest {

    private static final String[] SERVICES = {"identity", "scheduling", "episode", "prescription", "referral",
            "legacy", "insights"};

    private static final String[] CONTEXT_DOMAINS = {"..identity.internal.domain..", "..scheduling.internal.domain..",
            "..episode.internal.domain..", "..prescription.internal.domain..", "..referral.internal.domain..",
            "..legacy.internal.domain..", "..insights.internal.domain.."};

    private static final String[] PUBLIC_APIS = {"com.redsaludandina.identity.api",
            "com.redsaludandina.scheduling.api", "com.redsaludandina.episode.api",
            "com.redsaludandina.prescription.api", "com.redsaludandina.referral.api",
            "com.redsaludandina.legacy.api", "com.redsaludandina.insights.api"};

    private static JavaClasses classes;

    /**
     * Importa todo com.redsaludandina (sin pruebas) y comprueba que realmente ve las clases de los
     * servicios: si el classpath estuviera vacío, las reglas pasarían "en falso".
     */
    @BeforeAll
    static void importClasses() throws ClassNotFoundException {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.redsaludandina");
        Class<?> marker = Class.forName("com.redsaludandina.episode.internal.domain.model.Episode");
        if (!classes.contain(marker)) {
            throw new IllegalStateException("El módulo architecture no ve las clases de los servicios");
        }
    }

    @Test
    @DisplayName("Los comandos no devuelven datos")
    void commandHandlersReturnNothing() {
        methods().that().areDeclaredInClassesThat().implement(CommandHandler.class).and().haveName("handle")
                .should().haveRawReturnType(void.class)
                .check(classes);
    }

    @Test
    @DisplayName("Las consultas no tocan el lado de escritura")
    void queriesDoNotTouchTheWriteSide() {
        noClasses().that().implement(QueryHandler.class)
                .should().dependOnClassesThat().resideInAnyPackage(CONTEXT_DOMAINS)
                .orShould().dependOnClassesThat().resideInAnyPackage("..application.command..",
                        "..shared.application.messaging..")
                .orShould().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                .orShould().dependOnClassesThat().haveSimpleName("UnitOfWork")
                .check(classes);
    }

    @Test
    @DisplayName("Los modelos de lectura no dependen del dominio")
    void readModelsDoNotDependOnTheDomain() {
        noClasses().that().resideInAPackage("..application.query..")
                .should().dependOnClassesThat().resideInAnyPackage(CONTEXT_DOMAINS)
                .check(classes);
    }

    @Test
    @DisplayName("El dominio es puro: ni Spring, ni JPA, ni otras capas")
    void domainIsPure() {
        noClasses().that().resideInAPackage("..domain..").and().doNotHaveSimpleName("package-info")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..",
                        "..application..", "..infrastructure..")
                .check(classes);
    }

    @Test
    @DisplayName("La aplicación no depende de frameworks ni de infraestructura")
    void applicationIsFrameworkFree() {
        noClasses().that().resideInAPackage("..application..").and().doNotHaveSimpleName("package-info")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..",
                        "..infrastructure..")
                .check(classes);
    }

    @Test
    @DisplayName("La API no depende del dominio ni de la infraestructura")
    void apiDoesNotSeeTheInside() {
        noClasses().that().resideInAnyPackage(PUBLIC_APIS)
                .should().dependOnClassesThat().resideInAnyPackage("..internal.domain..", "..internal.infrastructure..")
                .check(classes);
    }

    @Test
    @DisplayName("El contrato publicado de Identidad no ve el interior de ningún servicio")
    void publishedContractStaysOnTheSurface() {
        noClasses().that().resideInAPackage("com.redsaludandina.identity.api.client")
                .should().dependOnClassesThat().resideInAPackage("..internal..")
                .check(classes);
    }

    @Test
    @DisplayName("Un servicio no depende del interior de otro")
    void servicesOnlyMeetThroughThePublishedContract() {
        for (String service : SERVICES) {
            noClasses().that().resideInAPackage("com.redsaludandina." + service + "..")
                    .should().dependOnClassesThat(SlicesOf.anotherServiceExceptItsContract(service))
                    .check(classes);
        }
    }

    @Test
    @DisplayName("Los módulos no tienen dependencias cíclicas")
    void noCyclesBetweenModules() {
        SlicesRuleDefinition.slices().matching("com.redsaludandina.(*)..").should().beFreeOfCycles().check(classes);
    }

    @Test
    @DisplayName("Los adaptadores JPA viven en infraestructura")
    void jpaEntitiesLiveInInfrastructure() {
        classes().that().areAnnotatedWith("jakarta.persistence.Entity")
                .should().resideInAPackage("..infrastructure..")
                .check(classes);
    }
}
