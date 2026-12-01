package com.brewlab;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/**
 * Configuración exclusiva de pruebas automatizadas: provee un {@link DataSource} limpio en memoria
 * (H2 en modo compatible PostgreSQL) con exactamente las mismas 15 tablas del esquema PostgreSQL 15
 * externo de BrewLab v1.0.0, sin crear archivos en disco ni tocar el servidor PostgreSQL del estudiante.
 */
@TestConfiguration
public class TestPostgreSqlCompatibleDataSourceConfig {

    private static final String[] DDL_STATEMENTS = new String[] {
            """
            CREATE TABLE IF NOT EXISTS users (
              id VARCHAR(36) NOT NULL PRIMARY KEY,
              email VARCHAR(190) NOT NULL UNIQUE,
              display_name VARCHAR(120) NOT NULL,
              password_hash VARCHAR(255) NOT NULL,
              role VARCHAR(20) NOT NULL DEFAULT 'USUARIO',
              active BOOLEAN NOT NULL DEFAULT TRUE,
              is_demo BOOLEAN NOT NULL DEFAULT FALSE,
              token_version INT NOT NULL DEFAULT 1,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              last_login_at TIMESTAMP NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS coffee_lots (
              id VARCHAR(36) NOT NULL PRIMARY KEY,
              user_id VARCHAR(36) NOT NULL,
              code VARCHAR(64) NOT NULL,
              name VARCHAR(180) NOT NULL,
              country VARCHAR(100) NULL,
              region VARCHAR(100) NULL,
              municipality VARCHAR(100) NULL,
              farm VARCHAR(140) NULL,
              producer VARCHAR(140) NULL,
              species VARCHAR(80) NULL,
              variety VARCHAR(140) NULL,
              process VARCHAR(120) NULL,
              altitude_min INT NULL,
              altitude_max INT NULL,
              harvest VARCHAR(40) NULL,
              received_on DATE NULL,
              moisture_pct DOUBLE PRECISION NULL,
              density DOUBLE PRECISION NULL,
              screen_size VARCHAR(40) NULL,
              notes TEXT NULL,
              is_demo BOOLEAN NOT NULL DEFAULT FALSE,
              archived_at TIMESTAMP NULL,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              CONSTRAINT fk_coffee_lots_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS roast_batches (
              id VARCHAR(36) NOT NULL PRIMARY KEY,
              user_id VARCHAR(36) NOT NULL,
              coffee_lot_id VARCHAR(36) NOT NULL,
              batch_code VARCHAR(64) NOT NULL,
              roast_date DATE NOT NULL,
              roast_level VARCHAR(60) NULL,
              roaster VARCHAR(140) NULL,
              machine VARCHAR(140) NULL,
              roast_notes TEXT NULL,
              weight_loss_pct DOUBLE PRECISION NULL,
              agtron DOUBLE PRECISION NULL,
              opened_on DATE NULL,
              preferred_by_date DATE NULL,
              available_weight_g DOUBLE PRECISION NULL,
              is_demo BOOLEAN NOT NULL DEFAULT FALSE,
              archived_at TIMESTAMP NULL,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              CONSTRAINT fk_roast_batches_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
              CONSTRAINT fk_roast_batches_lot FOREIGN KEY (coffee_lot_id) REFERENCES coffee_lots (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS equipment (
              id VARCHAR(36) NOT NULL PRIMARY KEY,
              user_id VARCHAR(36) NOT NULL,
              type VARCHAR(40) NOT NULL,
              brand VARCHAR(100) NULL,
              model VARCHAR(120) NULL,
              name VARCHAR(160) NOT NULL,
              settings_scale VARCHAR(140) NULL,
              notes TEXT NULL,
              is_demo BOOLEAN NOT NULL DEFAULT FALSE,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              CONSTRAINT fk_equipment_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS water_profiles (
              id VARCHAR(36) NOT NULL PRIMARY KEY,
              user_id VARCHAR(36) NOT NULL,
              name VARCHAR(160) NOT NULL,
              source VARCHAR(140) NULL,
              tds_ppm DOUBLE PRECISION NULL,
              hardness_gh DOUBLE PRECISION NULL,
              alkalinity_kh DOUBLE PRECISION NULL,
              minerals VARCHAR(240) NULL,
              measured_at DATE NULL,
              notes TEXT NULL,
              is_demo BOOLEAN NOT NULL DEFAULT FALSE,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              CONSTRAINT fk_water_profiles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS recipes (
              id VARCHAR(36) NOT NULL PRIMARY KEY,
              user_id VARCHAR(36) NOT NULL,
              name VARCHAR(180) NOT NULL,
              method VARCHAR(80) NOT NULL,
              coffee_lot_id VARCHAR(36) NULL,
              roast_batch_id VARCHAR(36) NULL,
              dose_g DOUBLE PRECISION NOT NULL,
              water_g DOUBLE PRECISION NOT NULL,
              temperature_c DOUBLE PRECISION NULL,
              grind_setting VARCHAR(120) NULL,
              target_time_min_s INT NULL,
              target_time_max_s INT NULL,
              water_profile_id VARCHAR(36) NULL,
              notes TEXT NULL,
              version INT NOT NULL DEFAULT 1,
              is_demo BOOLEAN NOT NULL DEFAULT FALSE,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              CONSTRAINT fk_recipes_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
              CONSTRAINT fk_recipes_lot FOREIGN KEY (coffee_lot_id) REFERENCES coffee_lots (id) ON DELETE SET NULL,
              CONSTRAINT fk_recipes_batch FOREIGN KEY (roast_batch_id) REFERENCES roast_batches (id) ON DELETE SET NULL,
              CONSTRAINT fk_recipes_water FOREIGN KEY (water_profile_id) REFERENCES water_profiles (id) ON DELETE SET NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS recipe_equipment (
              recipe_id VARCHAR(36) NOT NULL,
              equipment_id VARCHAR(36) NOT NULL,
              PRIMARY KEY (recipe_id, equipment_id),
              CONSTRAINT fk_re_recipe FOREIGN KEY (recipe_id) REFERENCES recipes (id) ON DELETE CASCADE,
              CONSTRAINT fk_re_equipment FOREIGN KEY (equipment_id) REFERENCES equipment (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS recipe_steps (
              id VARCHAR(36) NOT NULL PRIMARY KEY,
              recipe_id VARCHAR(36) NOT NULL,
              step_order INT NOT NULL,
              title VARCHAR(140) NOT NULL,
              instruction TEXT NOT NULL,
              start_seconds INT NOT NULL,
              duration_seconds INT NULL,
              water_dose_g DOUBLE PRECISION NULL,
              cumulative_water_g DOUBLE PRECISION NULL,
              tolerance_seconds INT NULL,
              CONSTRAINT fk_recipe_steps_recipe FOREIGN KEY (recipe_id) REFERENCES recipes (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS brew_sessions (
              id VARCHAR(36) NOT NULL PRIMARY KEY,
              user_id VARCHAR(36) NOT NULL,
              recipe_id VARCHAR(36) NULL,
              coffee_lot_id VARCHAR(36) NULL,
              roast_batch_id VARCHAR(36) NULL,
              water_profile_id VARCHAR(36) NULL,
              status VARCHAR(24) NOT NULL,
              started_at TIMESTAMP NULL,
              paused_at TIMESTAMP NULL,
              accumulated_pause_ms BIGINT NOT NULL DEFAULT 0,
              completed_at TIMESTAMP NULL,
              planned_recipe_name VARCHAR(180) NOT NULL,
              planned_method VARCHAR(80) NOT NULL,
              planned_dose_g DOUBLE PRECISION NULL,
              planned_water_g DOUBLE PRECISION NULL,
              planned_temperature_c DOUBLE PRECISION NULL,
              planned_grind_setting VARCHAR(120) NULL,
              planned_target_time_min_s INT NULL,
              planned_target_time_max_s INT NULL,
              recipe_snapshot_json TEXT NOT NULL,
              actual_dose_g DOUBLE PRECISION NULL,
              actual_water_g DOUBLE PRECISION NULL,
              actual_temperature_c DOUBLE PRECISION NULL,
              actual_grind_setting VARCHAR(120) NULL,
              total_time_seconds INT NULL,
              final_beverage_weight_g DOUBLE PRECISION NULL,
              notes TEXT NULL,
              is_demo BOOLEAN NOT NULL DEFAULT FALSE,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              CONSTRAINT fk_bs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
              CONSTRAINT fk_bs_recipe FOREIGN KEY (recipe_id) REFERENCES recipes (id) ON DELETE SET NULL,
              CONSTRAINT fk_bs_lot FOREIGN KEY (coffee_lot_id) REFERENCES coffee_lots (id) ON DELETE SET NULL,
              CONSTRAINT fk_bs_batch FOREIGN KEY (roast_batch_id) REFERENCES roast_batches (id) ON DELETE SET NULL,
              CONSTRAINT fk_bs_water FOREIGN KEY (water_profile_id) REFERENCES water_profiles (id) ON DELETE SET NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS brew_session_equipment (
              brew_session_id VARCHAR(36) NOT NULL,
              equipment_id VARCHAR(36) NOT NULL,
              PRIMARY KEY (brew_session_id, equipment_id),
              CONSTRAINT fk_bse_session FOREIGN KEY (brew_session_id) REFERENCES brew_sessions (id) ON DELETE CASCADE,
              CONSTRAINT fk_bse_equipment FOREIGN KEY (equipment_id) REFERENCES equipment (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS brew_events (
              id VARCHAR(36) NOT NULL PRIMARY KEY,
              brew_session_id VARCHAR(36) NOT NULL,
              recipe_step_id VARCHAR(36) NULL,
              step_order INT NULL,
              event_type VARCHAR(40) NOT NULL,
              occurred_at TIMESTAMP NOT NULL,
              elapsed_ms BIGINT NOT NULL,
              target_value DOUBLE PRECISION NULL,
              actual_value DOUBLE PRECISION NULL,
              idempotency_key VARCHAR(96) NOT NULL,
              notes TEXT NULL,
              CONSTRAINT uq_brew_events_idem UNIQUE (brew_session_id, idempotency_key),
              CONSTRAINT fk_brew_events_session FOREIGN KEY (brew_session_id) REFERENCES brew_sessions (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS sensory_descriptors (
              id VARCHAR(40) NOT NULL PRIMARY KEY,
              user_id VARCHAR(36) NULL,
              family VARCHAR(80) NOT NULL,
              subfamily VARCHAR(80) NOT NULL,
              term VARCHAR(100) NOT NULL,
              color_hex VARCHAR(16) NOT NULL,
              taxonomy_version VARCHAR(30) NOT NULL,
              is_custom BOOLEAN NOT NULL DEFAULT FALSE,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              CONSTRAINT fk_sensory_descriptors_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS sensory_assessments (
              id VARCHAR(40) NOT NULL PRIMARY KEY,
              user_id VARCHAR(36) NOT NULL,
              coffee_lot_id VARCHAR(36) NULL,
              roast_batch_id VARCHAR(36) NULL,
              brew_session_id VARCHAR(36) NULL,
              evaluator_name VARCHAR(120) NOT NULL,
              assessed_on DATE NOT NULL,
              attribute_scale VARCHAR(20) NOT NULL,
              fragrance_aroma DOUBLE PRECISION NULL,
              flavor DOUBLE PRECISION NULL,
              acidity DOUBLE PRECISION NULL,
              sweetness DOUBLE PRECISION NULL,
              bitterness DOUBLE PRECISION NULL,
              body_texture DOUBLE PRECISION NULL,
              aftertaste DOUBLE PRECISION NULL,
              balance DOUBLE PRECISION NULL,
              descriptive_notes TEXT NULL,
              is_demo BOOLEAN NOT NULL DEFAULT FALSE,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              CONSTRAINT fk_sensory_assessments_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
              CONSTRAINT fk_sensory_assessments_lot FOREIGN KEY (coffee_lot_id) REFERENCES coffee_lots (id) ON DELETE SET NULL,
              CONSTRAINT fk_sensory_assessments_batch FOREIGN KEY (roast_batch_id) REFERENCES roast_batches (id) ON DELETE SET NULL,
              CONSTRAINT fk_sensory_assessments_session FOREIGN KEY (brew_session_id) REFERENCES brew_sessions (id) ON DELETE SET NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS assessment_descriptors (
              id VARCHAR(40) NOT NULL PRIMARY KEY,
              sensory_assessment_id VARCHAR(40) NOT NULL,
              descriptor_id VARCHAR(40) NOT NULL,
              intensity DOUBLE PRECISION NULL,
              scale VARCHAR(20) NOT NULL,
              notes VARCHAR(300) NULL,
              CONSTRAINT fk_assess_desc_assessment FOREIGN KEY (sensory_assessment_id) REFERENCES sensory_assessments (id) ON DELETE CASCADE,
              CONSTRAINT fk_assess_desc_descriptor FOREIGN KEY (descriptor_id) REFERENCES sensory_descriptors (id) ON DELETE CASCADE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS preference_records (
              id VARCHAR(40) NOT NULL PRIMARY KEY,
              sensory_assessment_id VARCHAR(40) NOT NULL UNIQUE,
              user_id VARCHAR(36) NOT NULL,
              overall_liking DOUBLE PRECISION NULL,
              liking_scale VARCHAR(20) NOT NULL,
              would_repeat VARCHAR(20) NULL,
              affective_context VARCHAR(200) NULL,
              affective_notes TEXT NULL,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              CONSTRAINT fk_preference_assessment FOREIGN KEY (sensory_assessment_id) REFERENCES sensory_assessments (id) ON DELETE CASCADE,
              CONSTRAINT fk_preference_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
            )
            """
    };

    @Bean
    @Primary
    public DataSource testDataSource() {
        String memName = "brewlab_v1_test_" + UUID.randomUUID().toString().replace("-", "");
        HikariConfig hc = new HikariConfig();
        hc.setDriverClassName("org.h2.Driver");
        hc.setJdbcUrl("jdbc:h2:mem:" + memName
                + ";DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH");
        hc.setUsername("sa");
        hc.setPassword("");
        hc.setMaximumPoolSize(4);
        hc.setPoolName("BrewLab-v1-TestMem");
        HikariDataSource ds = new HikariDataSource(hc);
        try (Connection c = ds.getConnection(); Statement st = c.createStatement()) {
            for (String ddl : DDL_STATEMENTS) {
                st.execute(ddl);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error creando esquema de 15 tablas en memoria para pruebas", e);
        }
        return ds;
    }
}
