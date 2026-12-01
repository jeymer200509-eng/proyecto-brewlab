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
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Configuración del pool JDBC ({@link HikariDataSource}) contra el servidor PostgreSQL externo.
 * <p>
 * Soporta tanto {@code BREWLAB_DB_URL}/{@code BREWLAB_DB_USER}/{@code BREWLAB_DB_PASSWORD}
 * (desarrollo local) como {@code DATABASE_URL} estándar de nube ({@code postgresql://user:pass@host:port/db}).
 * La base de datos y sus 15 tablas se crean por aparte en PostgreSQL; el proyecto no incrusta
 * archivos de base de datos ni scripts SQL.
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

    private record ResolvedConnection(String jdbcUrl, String user, String password) {
    }

    @Bean
    @ConditionalOnMissingBean(DataSource.class)
    public HikariDataSource dataSource(
            @Value("${brewlab.db.url:jdbc:postgresql://localhost:5434/brewlab_sprint3}") String dbUrl,
            @Value("${brewlab.db.user:brewlab_user}") String dbUser,
            @Value("${brewlab.db.password:brewlab_pass}") String dbPassword,
            @Value("${DATABASE_URL:}") String cloudDatabaseUrl,
            @Value("${brewlab.db.pool-size:8}") int poolSize) {

        ResolvedConnection resolved = resolveConnection(dbUrl, dbUser, dbPassword, cloudDatabaseUrl);
        HikariConfig hc = new HikariConfig();
        hc.setDriverClassName("org.postgresql.Driver");
        hc.setJdbcUrl(resolved.jdbcUrl());
        hc.setUsername(resolved.user());
        hc.setPassword(resolved.password());
        hc.setMaximumPoolSize(poolSize);
        hc.setPoolName("BrewLab-v1-PostgreSQL");
        LOG.info("Configurando conexión a PostgreSQL externo: {}", sanitizeUrl(resolved.jdbcUrl()));
        return new HikariDataSource(hc);
    }

    @Bean
    public DatabaseMetadata databaseMetadata(
            DataSource dataSource,
            @Value("${brewlab.db.url:jdbc:postgresql://localhost:5434/brewlab_sprint3}") String dbUrl,
            @Value("${brewlab.db.user:brewlab_user}") String dbUser,
            @Value("${brewlab.db.password:brewlab_pass}") String dbPassword,
            @Value("${DATABASE_URL:}") String cloudDatabaseUrl) {

        ResolvedConnection resolved = resolveConnection(dbUrl, dbUser, dbPassword, cloudDatabaseUrl);
        String safeUrl = sanitizeUrl(resolved.jdbcUrl());
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            String version = conn.getMetaData().getDatabaseProductVersion();
            String label = product + (version != null && !version.isBlank() ? " " + version : "");
            if (product != null && product.toLowerCase().contains("postgresql")) {
                label = "PostgreSQL externo (" + safeUrl + ")";
            }
            return new DatabaseMetadata(label, "v1.0.0 · 15 tablas externas", true);
        } catch (SQLException e) {
            LOG.warn("No se pudo leer metadata inicial de la base de datos: {}", e.getMessage());
            return new DatabaseMetadata("PostgreSQL (" + safeUrl + ")", "v1.0.0 · pendiente verificación", false);
        }
    }

    static ResolvedConnection resolveConnection(String dbUrl, String dbUser, String dbPassword, String cloudDatabaseUrl) {
        String explicitBrewlabUrl = System.getenv("BREWLAB_DB_URL");
        boolean hasExplicitBrewlabUrl = explicitBrewlabUrl != null && !explicitBrewlabUrl.isBlank();
        if (!hasExplicitBrewlabUrl && cloudDatabaseUrl != null && !cloudDatabaseUrl.isBlank()) {
            String trimmed = cloudDatabaseUrl.trim();
            if (trimmed.startsWith("postgres://") || trimmed.startsWith("postgresql://")) {
                URI uri = URI.create(trimmed);
                String host = uri.getHost();
                int port = uri.getPort() > 0 ? uri.getPort() : 5432;
                String path = uri.getPath() != null && !uri.getPath().isBlank() ? uri.getPath() : "/postgres";
                String query = uri.getQuery();
                String jdbc = "jdbc:postgresql://" + host + ":" + port + path
                        + (query != null && !query.isBlank() ? "?" + query : "");
                String user = dbUser;
                String pass = dbPassword;
                String userInfo = uri.getRawUserInfo();
                if (userInfo != null && !userInfo.isBlank()) {
                    int colon = userInfo.indexOf(':');
                    if (colon >= 0) {
                        user = URLDecoder.decode(userInfo.substring(0, colon), StandardCharsets.UTF_8);
                        pass = URLDecoder.decode(userInfo.substring(colon + 1), StandardCharsets.UTF_8);
                    } else {
                        user = URLDecoder.decode(userInfo, StandardCharsets.UTF_8);
                    }
                }
                return new ResolvedConnection(jdbc, user, pass);
            }
            if (trimmed.startsWith("jdbc:postgresql://")) {
                return new ResolvedConnection(trimmed, dbUser, dbPassword);
            }
        }
        return new ResolvedConnection(dbUrl, dbUser, dbPassword);
    }

    private static String sanitizeUrl(String url) {
        if (url == null) {
            return "";
        }
        int q = url.indexOf('?');
        String noQuery = q >= 0 ? url.substring(0, q) : url;
        int at = noQuery.indexOf('@');
        if (at >= 0) {
            int schemeEnd = noQuery.indexOf("://");
            if (schemeEnd >= 0 && schemeEnd < at) {
                return noQuery.substring(0, schemeEnd + 3) + noQuery.substring(at + 1);
            }
        }
        return noQuery;
    }
}
