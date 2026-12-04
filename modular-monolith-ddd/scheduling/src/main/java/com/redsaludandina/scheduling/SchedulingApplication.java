package com.redsaludandina.scheduling;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del servicio scheduling (puerto 8082): cupos del especialista y su reserva. Publica
 * SlotBooked (consumido por referral e insights).
 */
@SpringBootApplication(scanBasePackages = {"com.redsaludandina.scheduling", "com.redsaludandina.shared"})
public class SchedulingApplication {

    public static void main(String[] args) {
        SpringApplication.run(SchedulingApplication.class, args);
    }
}
