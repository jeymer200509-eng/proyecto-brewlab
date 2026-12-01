package com.brewlab.data.repositories;

import com.brewlab.domain.model.Role;
import com.brewlab.domain.model.User;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Repositorio JDBC de cuentas de usuario ({@code users}), con soporte para perfiles
 * ({@link Role}), estado activo/inactivo (HU-03) y revocación inmediata por {@code token_version}.
 */
@Repository
public class UserRepository {
    private final DataSource dataSource;

    public UserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public User create(String id, String email, String displayName, String passwordHash,
                       Role role, boolean active, boolean demo, Instant now) {
        String normalizedEmail = normalizeEmail(email);
        Role effectiveRole = role != null ? role : Role.USUARIO;
        String sql = "INSERT INTO users (id, email, display_name, password_hash, role, active, is_demo, "
                + "token_version, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, 1, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            Timestamp ts = Timestamp.from(now);
            ps.setString(1, id);
            ps.setString(2, normalizedEmail);
            ps.setString(3, displayName.trim());
            ps.setString(4, passwordHash);
            ps.setString(5, effectiveRole.getCode());
            ps.setBoolean(6, active);
            ps.setBoolean(7, demo);
            ps.setTimestamp(8, ts);
            ps.setTimestamp(9, ts);
            ps.executeUpdate();
            return new User(id, normalizedEmail, displayName.trim(), passwordHash,
                    effectiveRole, active, demo, 1, now, now, null);
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo crear usuario", e);
        }
    }

    public User findById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return null;
        }
        String sql = "SELECT id, email, display_name, password_hash, role, active, is_demo, "
                + "token_version, created_at, updated_at, last_login_at FROM users WHERE id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error consultando usuario por ID", e);
        }
    }

    public User findByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        String sql = "SELECT id, email, display_name, password_hash, role, active, is_demo, "
                + "token_version, created_at, updated_at, last_login_at FROM users WHERE email = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, normalizeEmail(email));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error consultando usuario por correo", e);
        }
    }

    public List<User> findAll() {
        String sql = "SELECT id, email, display_name, password_hash, role, active, is_demo, "
                + "token_version, created_at, updated_at, last_login_at "
                + "FROM users ORDER BY created_at ASC";
        List<User> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException("Error listando usuarios", e);
        }
    }

    public void updateLastLogin(String userId, Instant when) {
        String sql = "UPDATE users SET last_login_at = ?, updated_at = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            Timestamp ts = Timestamp.from(when);
            ps.setTimestamp(1, ts);
            ps.setTimestamp(2, ts);
            ps.setString(3, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Error actualizando último acceso", e);
        }
    }

    /** Revoca todos los tokens JWT previos incrementando {@code token_version}. */
    public void incrementTokenVersion(String userId, Instant when) {
        String sql = "UPDATE users SET token_version = token_version + 1, updated_at = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.from(when));
            ps.setString(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Error revocando versión de token", e);
        }
    }

    /** Activa o desactiva la cuenta; al desactivar incrementa {@code token_version} para cerrar sesiones activas. */
    public void setActive(String userId, boolean active, Instant when) {
        String sql = active
                ? "UPDATE users SET active = TRUE, updated_at = ? WHERE id = ?"
                : "UPDATE users SET active = FALSE, token_version = token_version + 1, updated_at = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.from(when));
            ps.setString(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo actualizar el estado de la cuenta", e);
        }
    }

    /** Cambia el perfil del usuario y revoca el token vigente para reflejar el nuevo rol al reingresar. */
    public void updateRole(String userId, Role role, Instant when) {
        String sql = "UPDATE users SET role = ?, token_version = token_version + 1, updated_at = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, role.getCode());
            ps.setTimestamp(2, Timestamp.from(when));
            ps.setString(3, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo actualizar el perfil del usuario", e);
        }
    }

    public int countAll() {
        return countQuery("SELECT COUNT(*) FROM users");
    }

    public int countActive() {
        return countQuery("SELECT COUNT(*) FROM users WHERE active = TRUE");
    }

    public int countAdmins() {
        return countQuery("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'");
    }

    private int countQuery(String sql) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Error contando usuarios", e);
        }
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static User mapRow(ResultSet rs) throws SQLException {
        Timestamp createdTs = rs.getTimestamp("created_at");
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        Timestamp loginTs = rs.getTimestamp("last_login_at");
        Role role = Role.fromCode(rs.getString("role"));
        return new User(
                rs.getString("id"),
                rs.getString("email"),
                rs.getString("display_name"),
                rs.getString("password_hash"),
                role != null ? role : Role.USUARIO,
                rs.getBoolean("active"),
                rs.getBoolean("is_demo"),
                rs.getInt("token_version"),
                createdTs != null ? createdTs.toInstant() : Instant.EPOCH,
                updatedTs != null ? updatedTs.toInstant() : Instant.EPOCH,
                loginTs != null ? loginTs.toInstant() : null
        );
    }
}
