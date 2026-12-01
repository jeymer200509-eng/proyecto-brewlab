package com.brewlab.domain.model;

import java.time.Instant;
import java.util.Locale;

/** Cuenta de usuario de BrewLab con perfil de acceso ({@link Role}) y estado activo/inactivo. */
public final class User {
    private final String id;
    private final String email;
    private final String displayName;
    private final String passwordHash;
    private final Role role;
    private final boolean active;
    private final boolean demo;
    private final int tokenVersion;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Instant lastLoginAt;

    public User(String id, String email, String displayName, String passwordHash,
                Role role, boolean active, boolean demo, int tokenVersion,
                Instant createdAt, Instant updatedAt, Instant lastLoginAt) {
        this.id = id;
        this.email = email;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.role = role != null ? role : Role.USUARIO;
        this.active = active;
        this.demo = demo;
        this.tokenVersion = tokenVersion;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.lastLoginAt = lastLoginAt;
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** No exponer en vistas JSP. */
    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public String getRoleCode() {
        return role.getCode();
    }

    public String getRoleLabel() {
        return role.getLabel();
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isDemo() {
        return demo;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    /** Inicial para el avatar de la barra lateral. */
    public String getInitial() {
        String source = displayName == null || displayName.isEmpty() ? email : displayName;
        return source == null || source.isEmpty() ? "?" : source.substring(0, 1).toUpperCase(Locale.ROOT);
    }
}
