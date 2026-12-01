package com.brewlab;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Punto de entrada oficial Spring Boot ({@code spring.io}) del entregable Sprint 2 de BrewLab.
 * Incluye Sprint 1 (HU-01 a HU-08) más Recetas, Métodos, Secuencias de Vertido,
 * Preparación Guiada con Cronómetro e Historial (HU-09 a HU-14).
 */
@SpringBootApplication
public class BrewLabSprint2Application {

    public static void main(String[] args) {
        SpringApplication.run(BrewLabSprint2Application.class, args);
    }

    @Bean
    public Clock applicationClock(@Value("${brewlab.timezone:America/Bogota}") String timezone) {
        return Clock.system(ZoneId.of(timezone));
    }

    @Bean
    public ZoneId applicationZone(@Value("${brewlab.timezone:America/Bogota}") String timezone) {
        return ZoneId.of(timezone);
    }
}
