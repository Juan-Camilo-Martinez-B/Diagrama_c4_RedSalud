package com.redsaludandina.episode;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del servicio episode (puerto 8083). Atención clínica, adjuntos en S3 y sincronización
 * offline idempotente (ADR-003). Depende de identity-api para autorizar.
 */
@SpringBootApplication(scanBasePackages = {"com.redsaludandina.episode", "com.redsaludandina.shared"})
public class EpisodeApplication {

    public static void main(String[] args) {
        SpringApplication.run(EpisodeApplication.class, args);
    }
}
