package com.brewlab.domain.model;

import java.util.Locale;

/**
 * Perfiles de usuario definidos en el Plan de Trabajo de BrewLab (Tabla 2).
 */
public enum Role {
    USUARIO("USUARIO", "Usuario (Barista / Catador)"),
    ADMIN("ADMIN", "Administrador");

    private final String code;
    private final String label;

    Role(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public static Role fromCode(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (Role r : values()) {
            if (r.code.equals(normalized)) {
                return r;
            }
        }
        return null;
    }
}
