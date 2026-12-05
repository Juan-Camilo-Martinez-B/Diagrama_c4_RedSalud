package com.redsaludandina.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * La capa anticorrupción vive dentro del servicio de legado y nadie más la referencia.
 *
 * Reglas ArchUnit de ADR-002: el modelo del legado no sale de la ACL, la ACL solo se usa desde la
 * infraestructura de legacy, el núcleo de legacy no depende de infraestructura, ningún otro servicio
 * depende de legacy, solo el adaptador implementa LegacyHistorySource y los clientes del legado no conocen
 * el modelo canónico.
 */
class AntiCorruptionLayerTest {

    private static final String BASE = "com.redsaludandina";
    private static final String LEGACY = BASE + ".legacy..";
    private static final String LEGACY_DOMAIN = "..legacy.internal.domain..";
    private static final String LEGACY_APPLICATION = "..legacy.internal.application..";
    private static final String LEGACY_INFRASTRUCTURE = "..legacy.internal.infrastructure..";
    private static final String ACL = "..legacy.internal.infrastructure.acl..";
    private static final String ACL_ADAPTER = "..legacy.internal.infrastructure.acl.adapter..";
    private static final String ACL_LEGACY_MODEL = "..legacy.internal.infrastructure.acl.model..";
    private static final String ACL_CLIENTS = "..legacy.internal.infrastructure.acl.client..";
    private static final String[] OTHER_MODULES = {
            BASE + ".identity..", BASE + ".scheduling..", BASE + ".episode..", BASE + ".prescription..",
            BASE + ".referral..", BASE + ".insights.."};

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(BASE);
    }

    @Test
    @DisplayName("El modelo y los clientes del legado no salen de la ACL")
    void legacyModelStaysInsideTheAcl() {
        noClasses().that().resideOutsideOfPackage(ACL)
                .should().dependOnClassesThat().resideInAnyPackage(ACL_LEGACY_MODEL, ACL_CLIENTS)
                .because("solo la capa anticorrupción conoce el modelo del legado")
                .check(classes);
    }

    @Test
    @DisplayName("Nada fuera de la infraestructura de legado usa la ACL")
    void aclIsOnlyUsedFromLegacyInfrastructure() {
        noClasses().that().resideOutsideOfPackage(LEGACY_INFRASTRUCTURE)
                .should().dependOnClassesThat().resideInAPackage(ACL)
                .because("el núcleo llega al legado por puertos, no por la ACL")
                .check(classes);
    }

    @Test
    @DisplayName("El dominio y la aplicación de legado no dependen de infraestructura")
    void legacyCoreDoesNotDependOnInfrastructure() {
        noClasses().that().resideInAnyPackage(LEGACY_DOMAIN, LEGACY_APPLICATION)
                .should().dependOnClassesThat().resideInAPackage(LEGACY_INFRASTRUCTURE)
                .check(classes);
    }

    @Test
    @DisplayName("Ningún otro servicio depende de Legado: el historial se pide por HTTP")
    void otherServicesDoNotDependOnLegacy() {
        noClasses().that().resideOutsideOfPackage(LEGACY)
                .should().dependOnClassesThat().resideInAPackage(LEGACY)
                .check(classes);
    }

    @Test
    @DisplayName("Solo el adaptador de la ACL implementa LegacyHistorySource")
    void onlyTheAclAdapterImplementsTheLegacyPort() {
        classes().that().implement(BASE + ".legacy.internal.application.port.LegacyHistorySource")
                .should().resideInAPackage(ACL_ADAPTER)
                .check(classes);
    }

    @Test
    @DisplayName("La ACL no depende de otros contextos")
    void aclDoesNotDependOnOtherContexts() {
        noClasses().that().resideInAPackage(ACL)
                .should().dependOnClassesThat().resideInAnyPackage(OTHER_MODULES)
                .check(classes);
    }

    @Test
    @DisplayName("Los clientes y el modelo del legado no conocen el modelo canónico")
    void legacyClientsDoNotKnowTheCanonicalModel() {
        noClasses().that().resideInAnyPackage(ACL_CLIENTS, ACL_LEGACY_MODEL)
                .should().dependOnClassesThat().resideInAnyPackage(LEGACY_DOMAIN, LEGACY_APPLICATION)
                .because("la traducción vive solo en el traductor y el adaptador")
                .check(classes);
    }
}
