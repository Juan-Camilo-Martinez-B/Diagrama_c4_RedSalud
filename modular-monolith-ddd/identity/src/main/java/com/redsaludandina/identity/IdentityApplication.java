package com.redsaludandina.identity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del servicio identity (puerto 8081 en local). Escanea su propio paquete y {@code shared}
 * (SharedConfiguration, SecurityConfiguration, ErrorHandler, EventInboxController). Responsabilidad:
 * perfiles, roles y la decisión de acceso (autorización por rol Y atributo, ABAC).
 */
@SpringBootApplication(scanBasePackages = {"com.redsaludandina.identity", "com.redsaludandina.shared"})
public class IdentityApplication {

    public static void main(String[] args) {
        SpringApplication.run(IdentityApplication.class, args);
    }
}
