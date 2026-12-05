package com.redsaludandina.prescription;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del servicio prescription (puerto 8088): receta electrónica y aviso a la farmacia.
 * Publica y consume PrescriptionSigned dentro del mismo servicio (desacople por outbox).
 */
@SpringBootApplication(scanBasePackages = {"com.redsaludandina.prescription", "com.redsaludandina.shared"})
public class PrescriptionApplication {

    public static void main(String[] args) {
        SpringApplication.run(PrescriptionApplication.class, args);
    }
}
