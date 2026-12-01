package com.brewlab.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Configuración del pool JDBC ({@link HikariDataSource}) contra el servidor PostgreSQL 15 externo.
 * <p>
 * La base de datos ({@code brewlab_sprint3}) y sus 15 tablas se crean por aparte en PostgreSQL
 * (pgAdmin 4 / {@code psql}); el proyecto no incrusta archivos de base de datos ni scripts SQL.
 */
@Configuration
public class DatabaseConfig {
    private static final Logger LOG = LoggerFactory.getLogger(DatabaseConfig.class);

    public static final class DatabaseMetadata {
        private final String engineLabel;
        private final String schemaLabel;
        private final boolean connected;

        public DatabaseMetadata(String engineLabel, String schemaLabel, boolean connected) {
            this.engineLabel = engineLabel;
            this.schemaLabel = schemaLabel;
            this.connected = connected;
        }

        public String getEngineLabel() {
            return engineLabel;
        }

        public String getSchemaLabel() {
            return schemaLabel;
        }

        public boolean isConnected() {
            return connected;
        }
    }

    @Bean
    @ConditionalOnMissingBean(DataSource.class)
    public HikariDataSource dataSource(
            @Value("${brewlab.db.url:jdbc:postgresql://localhost:5434/brewlab_sprint3}") String dbUrl,
            @Value("${brewlab.db.user:brewlab_user}") String dbUser,
            @Value("${brewlab.db.password:brewlab_pass}") String dbPassword,
            @Value("${brewlab.db.pool-size:8}") int poolSize) {

        HikariConfig hc = new HikariConfig();
        hc.setDriverClassName("org.postgresql.Driver");
        hc.setJdbcUrl(dbUrl);
        hc.setUsername(dbUser);
        hc.setPassword(dbPassword);
        hc.setMaximumPoolSize(poolSize);
        hc.setPoolName("BrewLab-v1-PostgreSQL");
        LOG.info("Configurando conexión a PostgreSQL externo: {}", sanitizeUrl(dbUrl));
        return new HikariDataSource(hc);
    }

    @Bean
    public DatabaseMetadata databaseMetadata(DataSource dataSource,
                                             @Value("${brewlab.db.url:jdbc:postgresql://localhost:5434/brewlab_sprint3}") String dbUrl) {
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            String version = conn.getMetaData().getDatabaseProductVersion();
            String label = product + (version != null && !version.isBlank() ? " " + version : "");
            if (product != null && product.toLowerCase().contains("postgresql")) {
                label = "PostgreSQL externo (" + sanitizeUrl(dbUrl) + ")";
            }
            return new DatabaseMetadata(label, "v1.0.0 · 15 tablas externas", true);
        } catch (SQLException e) {
            LOG.warn("No se pudo leer metadata inicial de la base de datos: {}", e.getMessage());
            return new DatabaseMetadata("PostgreSQL (" + sanitizeUrl(dbUrl) + ")", "v1.0.0 · pendiente verificación", false);
        }
    }

    private static String sanitizeUrl(String url) {
        int q = url.indexOf('?');
        return q >= 0 ? url.substring(0, q) : url;
    }
}
