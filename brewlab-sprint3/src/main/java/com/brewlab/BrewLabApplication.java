package com.brewlab;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Punto de entrada oficial Spring Boot ({@code spring.io}) de BrewLab v1.0.0 (Sprint 3 — Entrega Final).
 * Integra las 20 historias de usuario (HU-01 a HU-20) más Landing Page pública con estética
 * Scientific Immersion y persistencia en PostgreSQL 15 externo.
 */
@SpringBootApplication
public class BrewLabApplication {

    public static void main(String[] args) {
        SpringApplication.run(BrewLabApplication.class, args);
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
