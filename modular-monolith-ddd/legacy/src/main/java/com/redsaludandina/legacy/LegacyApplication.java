package com.redsaludandina.legacy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del servicio legacy (puerto 8086). Es el ÚNICO que conoce el sistema clínico anterior
 * (ADR-002). Patrones: Anti-Corruption Layer, CQRS con modelo de lectura materializado, caché de dos
 * niveles y Circuit Breaker. Depende de identity-api para autorizar.
 */
@SpringBootApplication(scanBasePackages = {"com.redsaludandina.legacy", "com.redsaludandina.shared"})
public class LegacyApplication {

    public static void main(String[] args) {
        SpringApplication.run(LegacyApplication.class, args);
    }
}
