package com.redsaludandina.architecture;

import org.springframework.modulith.core.ApplicationModules;

/**
 * Punto único para obtener el modelo de módulos de RedSalud Andina.
 *
 * Se construye por paquete (no por la clase principal) porque la clase principal vive en el JAR app, que
 * este módulo no importa. El modelo es costoso de calcular, así que se arma una sola vez por ejecución.
 */
final class Modules {

    static final String BASE_PACKAGE = "com.redsaludandina";

    private static final ApplicationModules ALL = ApplicationModules.of(BASE_PACKAGE);

    private Modules() {
    }

    static ApplicationModules all() {
        return ALL;
    }
}
