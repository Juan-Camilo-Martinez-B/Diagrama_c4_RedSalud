package com.redsaludandina;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

/**
 * Monolito modular de RedSalud Andina: los siete contextos (identity, scheduling, episode, prescription,
 * referral, legacy e insights) corren en UN proceso y se empaquetan en UN JAR ejecutable
 * (app/target/redsalud-andina.jar). Es la unidad que va en la imagen Docker y se despliega en ECS.
 *
 * Escanea todo {@code com.redsaludandina}: así entran las *Configuration, controladores, entidades y
 * repositorios de cada módulo y de shared. Se excluyen las clases *Application de cada contexto, que solo
 * sirven para arrancarlo como servicio aparte. Los límites entre módulos siguen intactos: cada uno es un
 * JAR Maven distinto y ArchUnit (módulo architecture) prohíbe que uno vea el interior de otro.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(basePackages = "com.redsaludandina",
        excludeFilters = @ComponentScan.Filter(type = FilterType.REGEX,
                pattern = "com\\.redsaludandina\\.[a-z]+\\.[A-Za-z]+Application"))
public class RedSaludAndinaApplication {

    public static void main(String[] args) {
        SpringApplication.run(RedSaludAndinaApplication.class, args);
    }
}
