package com.redsaludandina;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Migra el esquema de cada módulo por separado, en la misma base de datos.
 *
 * Cada contexto sigue siendo dueño de su esquema y de su historial de Flyway (identity.flyway_schema_history,
 * episode.flyway_schema_history, ...), igual que cuando corre como servicio aparte. Spring Boot crea un solo
 * Flyway; esta estrategia reutiliza su configuración (DataSource, etc.) y lo ejecuta una vez por módulo con
 * {@code classpath:db/migration/<modulo>} más las ubicaciones extra de {@code redsalud.flyway.extra-locations.<modulo>}.
 * La autoconfiguración de JPA espera a que termine, así que las tablas existen antes de usarse.
 */
@Configuration
class ModuleMigrations {

    @Bean
    FlywayMigrationStrategy migrateEveryModule(Environment environment) {
        String[] modules = environment.getRequiredProperty("redsalud.modules", String[].class);
        return flyway -> {
            for (String module : modules) {
                Flyway.configure()
                        .configuration(flyway.getConfiguration())
                        .schemas(module)
                        .defaultSchema(module)
                        .createSchemas(true)
                        .locations(locationsOf(module, environment))
                        .load()
                        .migrate();
            }
        };
    }

    private static String[] locationsOf(String module, Environment environment) {
        List<String> locations = new ArrayList<>(List.of("classpath:db/migration/" + module));
        String extra = environment.getProperty("redsalud.flyway.extra-locations." + module, "");
        if (!extra.isBlank()) {
            locations.addAll(Arrays.asList(extra.split(",")));
        }
        return locations.toArray(String[]::new);
    }
}
