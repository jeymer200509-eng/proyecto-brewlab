package com.brewlab.data.repositories;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Repositorio de diagnóstico global exclusivamente para el perfil Administrador (HU-20).
 * Devuelve únicamente conteos agregados y estado de conectividad SQL, respetando la privacidad
 * de los registros individuales de cada usuario (Ley 1581 de 2012).
 */
@Repository
public class SystemStatusRepository {
    private static final String[] EXPECTED_TABLES = {
            "users",
            "coffee_lots",
            "roast_batches",
            "equipment",
            "water_profiles",
            "recipes",
            "recipe_equipment",
            "recipe_steps",
            "brew_sessions",
            "brew_session_equipment",
            "brew_events",
            "sensory_descriptors",
            "sensory_assessments",
            "assessment_descriptors",
            "preference_records"
    };

    private final DataSource dataSource;

    public SystemStatusRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public static final class TableHealth {
        private final String tableName;
        private final boolean accessible;
        private final int rowCount;

        public TableHealth(String tableName, boolean accessible, int rowCount) {
            this.tableName = tableName;
            this.accessible = accessible;
            this.rowCount = rowCount;
        }

        public String getTableName() { return tableName; }
        public boolean isAccessible() { return accessible; }
        public int getRowCount() { return rowCount; }
    }

    public Map<String, TableHealth> inspectAllTables() {
        Map<String, TableHealth> result = new LinkedHashMap<>();
        try (Connection c = dataSource.getConnection()) {
            for (String table : EXPECTED_TABLES) {
                try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM " + table);
                     ResultSet rs = ps.executeQuery()) {
                    int count = rs.next() ? rs.getInt(1) : 0;
                    result.put(table, new TableHealth(table, true, count));
                } catch (SQLException ex) {
                    result.put(table, new TableHealth(table, false, 0));
                }
            }
        } catch (SQLException e) {
            for (String table : EXPECTED_TABLES) {
                result.put(table, new TableHealth(table, false, 0));
            }
        }
        return result;
    }

    public boolean isDatabaseReachable() {
        try (Connection c = dataSource.getConnection()) {
            return c.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }
}
