package com.redsaludandina.episode;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.redsaludandina.episode", "com.redsaludandina.shared"})
public class EpisodeApplication {

    public static void main(String[] args) {
        SpringApplication.run(EpisodeApplication.class, args);
    }
}
