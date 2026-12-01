package com.brewlab.domain.validation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Errores de validación por campo. */
public final class FieldErrors {
    private final Map<String, String> errors = new LinkedHashMap<>();

    public FieldErrors add(String field, String message) {
        if (!errors.containsKey(field)) {
            errors.put(field, message);
        }
        return this;
    }

    public boolean isEmpty() {
        return errors.isEmpty();
    }

    public boolean has(String field) {
        return errors.containsKey(field);
    }

    public String messageFor(String field) {
        return errors.get(field);
    }

    public Map<String, String> asMap() {
        return Collections.unmodifiableMap(errors);
    }
}
