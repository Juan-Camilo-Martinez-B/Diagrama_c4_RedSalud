package com.redsaludandina.insights;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del servicio insights (puerto 8087). Lado de escritura = consumidores de eventos
 * (AuditConsumer, IndicatorProjection). Lado de lectura = InsightsQueryController (CQRS puro).
 */
@SpringBootApplication(scanBasePackages = {"com.redsaludandina.insights", "com.redsaludandina.shared"})
public class InsightsApplication {

    public static void main(String[] args) {
        SpringApplication.run(InsightsApplication.class, args);
    }
}
