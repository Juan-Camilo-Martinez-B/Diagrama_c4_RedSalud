package com.redsaludandina.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.stream.Stream;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Punto único de verdad sobre los módulos de RedSalud Andina para todas las pruebas de arquitectura.
 *
 * Ninguna prueba escribe a mano la lista de contextos ni sus paquetes: todo sale del modelo de Spring
 * Modulith ({@link ApplicationModules}). Si mañana se agrega un módulo, las reglas lo cubren sin cambios.
 *
 * El modelo se construye por paquete (no por la clase principal) porque la clase principal vive en el JAR
 * app, que este módulo no importa. Tanto el modelo como las clases de ArchUnit son costosos de calcular,
 * así que se arman una sola vez por ejecución.
 */
final class Modules {

    static final String BASE_PACKAGE = "com.redsaludandina";

    /** El núcleo compartido es un módulo, pero no un contexto de negocio: no tiene API REST ni interior. */
    static final String SHARED = "shared";

    private static final String MARKER_TYPE = BASE_PACKAGE + ".episode.internal.domain.model.Episode";

    private static final ApplicationModules ALL = ApplicationModules.of(BASE_PACKAGE);

    private static final JavaClasses CLASSES = importClasses();

    private Modules() {
    }

    static ApplicationModules all() {
        return ALL;
    }

    static JavaClasses classes() {
        return CLASSES;
    }

    /** Los siete contextos de negocio: todos los módulos menos el núcleo compartido. */
    static Stream<ApplicationModule> business() {
        return ALL.stream().filter(module -> !SHARED.equals(module.getName()));
    }

    static ApplicationModule named(String name) {
        return ALL.getModuleByName(name)
                .orElseThrow(() -> new IllegalStateException("No existe el módulo " + name));
    }

    static String basePackageOf(ApplicationModule module) {
        return module.getBasePackage().getName();
    }

    /** Patrón ArchUnit de una capa dentro de un módulo, por ejemplo {@code com.redsaludandina.episode.internal.domain..}. */
    static String layerOf(ApplicationModule module, String layer) {
        return basePackageOf(module) + "." + layer + "..";
    }

    /** Patrón ArchUnit de una capa en cualquier nivel del módulo, por ejemplo {@code com.redsaludandina.shared..domain..}. */
    static String anywhereIn(ApplicationModule module, String layer) {
        return basePackageOf(module) + ".." + layer + "..";
    }

    /** La misma capa en todos los contextos de negocio. */
    static String[] layerInEveryBusinessModule(String layer) {
        return business().map(module -> layerOf(module, layer)).toArray(String[]::new);
    }

    /**
     * Importa com.redsaludandina (sin pruebas) y comprueba que realmente ve las clases de los módulos: si el
     * classpath estuviera vacío, las reglas pasarían "en falso".
     */
    private static JavaClasses importClasses() {
        JavaClasses imported = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(BASE_PACKAGE);
        if (!imported.contain(MARKER_TYPE)) {
            throw new IllegalStateException("El módulo architecture no ve las clases de los módulos");
        }
        return imported;
    }
}
