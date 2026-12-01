package com.brewlab;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Punto de entrada oficial Spring Boot ({@code spring.io}) del entregable Sprint 1 de BrewLab.
 */
@SpringBootApplication
public class BrewLabSprint1Application {

    public static void main(String[] args) {
        SpringApplication.run(BrewLabSprint1Application.class, args);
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
