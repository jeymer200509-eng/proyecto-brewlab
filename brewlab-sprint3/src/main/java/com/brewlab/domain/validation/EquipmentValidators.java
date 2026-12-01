package com.brewlab.domain.validation;

import com.brewlab.domain.model.Equipment;
import com.brewlab.domain.model.WaterProfile;

/** Validadores de dominio puros para equipos de preparación y perfiles de agua (HU-07). */
public final class EquipmentValidators {

    private EquipmentValidators() {
    }

    public static FieldErrors validateEquipment(Equipment eq) {
        FieldErrors errors = new FieldErrors();
        if (eq.getType() == null || eq.getType().trim().isEmpty()) {
            errors.add("type", "Selecciona el tipo de equipo.");
        }
        if (eq.getName() == null || eq.getName().trim().isEmpty()) {
            errors.add("name", "El nombre identificativo del equipo es obligatorio.");
        }
        return errors;
    }

    public static FieldErrors validateWaterProfile(WaterProfile wp) {
        FieldErrors errors = new FieldErrors();
        if (wp.getName() == null || wp.getName().trim().isEmpty()) {
            errors.add("name", "El nombre del perfil de agua es obligatorio.");
        }
        if (wp.getTdsPpm() != null && wp.getTdsPpm().doubleValue() < 0) {
            errors.add("tdsPpm", "El TDS no puede ser negativo.");
        }
        if (wp.getHardnessGh() != null && wp.getHardnessGh().doubleValue() < 0) {
            errors.add("hardnessGh", "La dureza no puede ser negativa.");
        }
        if (wp.getAlkalinityKh() != null && wp.getAlkalinityKh().doubleValue() < 0) {
            errors.add("alkalinityKh", "La alcalinidad no puede ser negativa.");
        }
        return errors;
    }
}
