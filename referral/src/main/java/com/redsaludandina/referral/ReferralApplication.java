package com.redsaludandina.referral;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del servicio referral (puerto 8085): interconsulta rural → especialista. Avanza por
 * eventos de otros servicios (SlotBooked, PatientAttended) y publica ReferralRequested/ReferralClosed.
 */
@SpringBootApplication(scanBasePackages = {"com.redsaludandina.referral", "com.redsaludandina.shared"})
public class ReferralApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReferralApplication.class, args);
    }
}
