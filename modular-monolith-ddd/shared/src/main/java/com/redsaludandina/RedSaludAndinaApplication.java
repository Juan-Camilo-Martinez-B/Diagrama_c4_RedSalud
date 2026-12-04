package com.redsaludandina;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Monolito modular de teleconsulta rural de RedSalud Andina. Un paquete por contexto delimitado del
 * caso: identity, scheduling, episode, prescription, referral, legacy e insights.
 *
 * NOTA DE ARQUITECTURA: esta clase es un vestigio de la etapa de monolito modular. Hoy cada contexto
 * arranca con su propia clase *Application (IdentityApplication, EpisodeApplication, ...) que escanea su
 * paquete más {@code com.redsaludandina.shared}. Ver ADR-001 (un servicio por contexto).
 */
@SpringBootApplication
public class RedSaludAndinaApplication {

    public static void main(String[] args) {
        SpringApplication.run(RedSaludAndinaApplication.class, args);
    }
}
