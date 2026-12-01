package com.brewlab.config;

import com.brewlab.data.db.SchemaMigrator;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Configuración del pool JDBC ({@link HikariDataSource}) y migraciones versionadas ({@link SchemaMigrator}).
 * Utiliza PostgreSQL cuando está disponible en el entorno y respalda automáticamente con H2 en modo
 * PostgreSQL para ejecución inmediata en desarrollo y pruebas automatizadas.
 */
@Configuration
public class DatabaseConfig {
    private static final Logger LOG = LoggerFactory.getLogger(DatabaseConfig.class);

    public static final class DatabaseMetadata {
        private final String engineLabel;
        private final int schemaVersion;
        private final boolean usingFallback;

        public DatabaseMetadata(String engineLabel, int schemaVersion, boolean usingFallback) {
            this.engineLabel = engineLabel;
            this.schemaVersion = schemaVersion;
            this.usingFallback = usingFallback;
        }

        public String getEngineLabel() {
            return engineLabel;
        }

        public int getSchemaVersion() {
            return schemaVersion;
        }

        public boolean isUsingFallback() {
            return usingFallback;
        }
    }

    @Bean
    public HikariDataSource dataSource(
            @Value("${brewlab.db.url:jdbc:postgresql://localhost:5432/brewlab_sprint1}") String dbUrl,
            @Value("${brewlab.db.user:postgres}") String dbUser,
            @Value("${brewlab.db.password:postgres}") String dbPassword,
            @Value("${brewlab.db.pool-size:8}") int poolSize,
            @Value("${brewlab.db.in-memory:false}") boolean inMemory,
            @Value("${brewlab.db.local-path:./data/brewlab_sprint1_db}") String localPath) {

        if (inMemory) {
            String memName = "brewlab_s1_test_" + UUID.randomUUID().toString().replace("-", "");
            HikariConfig hc = new HikariConfig();
            hc.setDriverClassName("org.h2.Driver");
            hc.setJdbcUrl("jdbc:h2:mem:" + memName
                    + ";DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH");
            hc.setUsername("sa");
            hc.setPassword("");
            hc.setMaximumPoolSize(4);
            hc.setPoolName("BrewLab-S1-TestSQL");
            return new HikariDataSource(hc);
        }

        if (canConnectPostgres(dbUrl, dbUser, dbPassword)) {
            HikariConfig hc = new HikariConfig();
            hc.setDriverClassName("org.postgresql.Driver");
            hc.setJdbcUrl(dbUrl);
            hc.setUsername(dbUser);
            hc.setPassword(dbPassword);
            hc.setMaximumPoolSize(poolSize);
            hc.setPoolName("BrewLab-S1-PostgreSQL");
            LOG.info("Conectado a PostgreSQL: {}", sanitizeUrl(dbUrl));
            return new HikariDataSource(hc);
        }

        File dbFile = new File(localPath).getAbsoluteFile();
        File parent = dbFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            LOG.warn("No se pudo crear directorio local para base de datos: {}", parent.getAbsolutePath());
        }
        String h2Url = "jdbc:h2:file:" + dbFile.getAbsolutePath().replace('\\', '/')
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;AUTO_SERVER=TRUE";
        LOG.info("PostgreSQL externo no detectado; usando base SQL local compatible PostgreSQL en {}",
                dbFile.getAbsolutePath());
        HikariConfig hc = new HikariConfig();
        hc.setDriverClassName("org.h2.Driver");
        hc.setJdbcUrl(h2Url);
        hc.setUsername("sa");
        hc.setPassword("");
        hc.setMaximumPoolSize(poolSize);
        hc.setPoolName("BrewLab-S1-LocalSQL");
        return new HikariDataSource(hc);
    }

    @Bean
    public DatabaseMetadata databaseMetadata(DataSource dataSource,
                                             @Value("${brewlab.db.in-memory:false}") boolean inMemory,
                                             @Value("${brewlab.db.url:}") String dbUrl) {
        SchemaMigrator migrator = new SchemaMigrator(dataSource);
        migrator.migrate();
        int version = migrator.currentVersion();
        if (inMemory) {
            return new DatabaseMetadata("SQL Test (modo PostgreSQL en memoria)", version, true);
        }
        boolean isPostgres = isPostgresDataSource(dataSource);
        String label = isPostgres
                ? "PostgreSQL (" + sanitizeUrl(dbUrl) + ")"
                : "SQL Local en disco (modo compatible PostgreSQL)";
        return new DatabaseMetadata(label, version, !isPostgres);
    }

    private static boolean isPostgresDataSource(DataSource ds) {
        try (Connection c = ds.getConnection()) {
            String name = c.getMetaData().getDatabaseProductName();
            return name != null && name.toLowerCase().contains("postgresql");
        } catch (SQLException e) {
            return false;
        }
    }

    private static boolean canConnectPostgres(String url, String user, String password) {
        if (url == null || !url.startsWith("jdbc:postgresql:")) {
            return false;
        }
        try {
            Class.forName("org.postgresql.Driver");
            DriverManager.setLoginTimeout(2);
            try (Connection conn = DriverManager.getConnection(url, user, password)) {
                return conn.isValid(2);
            }
        } catch (ClassNotFoundException | SQLException e) {
            LOG.debug("PostgreSQL no disponible ({}); se usará SQL local compatible PostgreSQL.", e.getMessage());
            return false;
        }
    }

    private static String sanitizeUrl(String url) {
        int q = url.indexOf('?');
        return q >= 0 ? url.substring(0, q) : url;
    }
}
