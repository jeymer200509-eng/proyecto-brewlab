package com.brewlab.domain.analytics;

import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.BrewSession;
import com.brewlab.domain.model.SensoryAssessment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Motor determinista de comparación entre dos o más {@link BrewSession} (HU-18).
 * <p>
 * Advierte explícitamente cuando faltan datos suficientes, cuando las sesiones pertenecen a
 * cafés o tuestes distintos, cuando cambian múltiples variables simultáneamente o cuando las
 * escalas sensoriales no coinciden. Jamás representa {@code null} como {@code 0}.
 */
public final class SessionComparison {

    public static final class ComparedItem {
        private final BrewSession session;
        private final SensoryAssessment assessment;
        private final String colorHex;

        public ComparedItem(BrewSession session, SensoryAssessment assessment, String colorHex) {
            this.session = session;
            this.assessment = assessment;
            this.colorHex = colorHex;
        }

        public BrewSession getSession() { return session; }
        public SensoryAssessment getAssessment() { return assessment; }
        public String getColorHex() { return colorHex; }
    }

    private static final String[] PALETTE = {
            "#edb17c", "#85e4e8", "#7bd389", "#e88d2a", "#d9779b", "#a992fa"
    };

    private final List<ComparedItem> items;
    private final List<String> changedVariables;
    private final List<String> contextWarnings;
    private final SensoryRadarChart radarChart;
    private final boolean sufficientData;

    private SessionComparison(List<ComparedItem> items, List<String> changedVariables,
                              List<String> contextWarnings, SensoryRadarChart radarChart,
                              boolean sufficientData) {
        this.items = Collections.unmodifiableList(items);
        this.changedVariables = Collections.unmodifiableList(changedVariables);
        this.contextWarnings = Collections.unmodifiableList(contextWarnings);
        this.radarChart = radarChart;
        this.sufficientData = sufficientData;
    }

    public static SessionComparison build(List<BrewSession> sessions,
                                          Map<String, SensoryAssessment> latestAssessmentBySessionId) {
        if (sessions == null || sessions.size() < 2) {
            List<String> warnings = new ArrayList<>();
            warnings.add("Datos insuficientes para comparar: selecciona al menos 2 sesiones de preparación (idealmente del mismo lote de café).");
            return new SessionComparison(
                    Collections.emptyList(),
                    Collections.emptyList(),
                    warnings,
                    SensoryRadarChart.build(Collections.emptyList(), Collections.emptyList(), Collections.emptyList()),
                    false
            );
        }

        List<ComparedItem> items = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        List<SensoryAssessment> assessments = new ArrayList<>();
        List<String> colors = new ArrayList<>();

        Set<String> lots = new LinkedHashSet<>();
        Set<String> batches = new LinkedHashSet<>();
        Set<String> methods = new LinkedHashSet<>();
        Set<String> doses = new LinkedHashSet<>();
        Set<String> waters = new LinkedHashSet<>();
        Set<String> temps = new LinkedHashSet<>();
        Set<String> grinds = new LinkedHashSet<>();
        Set<String> waterProfiles = new LinkedHashSet<>();
        Set<String> scales = new LinkedHashSet<>();
        int missingSensoryCount = 0;

        for (int i = 0; i < sessions.size(); i++) {
            BrewSession s = sessions.get(i);
            SensoryAssessment a = latestAssessmentBySessionId != null
                    ? latestAssessmentBySessionId.get(s.getId())
                    : null;
            if (a == null) {
                missingSensoryCount++;
            }
            String color = PALETTE[i % PALETTE.length];
            items.add(new ComparedItem(s, a, color));
            labels.add("#" + (i + 1) + " " + s.getPlannedRecipeName() + " (" + s.getPlannedMethod() + ")");
            assessments.add(a);
            colors.add(color);

            lots.add(safeKey(s.getCoffeeLotId()));
            batches.add(safeKey(s.getRoastBatchId()));
            methods.add(safeKey(s.getPlannedMethod()));
            doses.add(Formats.number(s.getActualDoseG() != null ? s.getActualDoseG() : s.getPlannedDoseG(), 1));
            waters.add(Formats.number(s.getActualWaterG() != null ? s.getActualWaterG() : s.getPlannedWaterG(), 1));
            temps.add(Formats.number(s.getActualTemperatureC() != null ? s.getActualTemperatureC() : s.getPlannedTemperatureC(), 1));
            grinds.add(safeKey(s.getActualGrindSetting() != null ? s.getActualGrindSetting() : s.getPlannedGrindSetting()));
            waterProfiles.add(safeKey(s.getWaterProfileId()));

            if (a != null && a.getAttributeScale() != null) {
                scales.add(a.getAttributeScale());
            }
        }

        List<String> changed = new ArrayList<>();
        if (lots.size() > 1) changed.add("Lote de café (CoffeeLot)");
        if (batches.size() > 1) changed.add("Lote de tostión (RoastBatch)");
        if (methods.size() > 1) changed.add("Método de extracción");
        if (doses.size() > 1) changed.add("Dosis de café (g)");
        if (waters.size() > 1) changed.add("Agua total (g)");
        if (temps.size() > 1) changed.add("Temperatura (°C)");
        if (grinds.size() > 1) changed.add("Ajuste de molienda");
        if (waterProfiles.size() > 1) changed.add("Perfil de agua");

        List<String> warnings = new ArrayList<>();
        if (lots.size() > 1) {
            warnings.add("Las sesiones comparadas pertenecen a distintos lotes de café (CoffeeLot). Las diferencias reflejan materia prima distinta además de la receta.");
        }
        if (batches.size() > 1) {
            warnings.add("Las sesiones comparadas usan distintos lotes de tostión (RoastBatch). Considera la edad desde tostión y el nivel de tueste.");
        }
        if (changed.size() > 1) {
            warnings.add("Cambiaron " + changed.size() + " variables simultáneamente ("
                    + String.join(", ", changed)
                    + "). Correlación no implica causalidad: modifica una sola variable a la vez para atribuir un efecto.");
        }
        if (missingSensoryCount > 0) {
            warnings.add(missingSensoryCount + " de las " + sessions.size()
                    + " sesiones comparadas aún no tienen evaluación sensorial vinculada (los datos ausentes se muestran como —, nunca como 0).");
        }
        if (scales.size() > 1) {
            warnings.add("Las evaluaciones sensoriales usan escalas distintas ("
                    + String.join(" vs ", scales) + "). No se superponen en un mismo polígono radar.");
        }

        SensoryRadarChart radar = SensoryRadarChart.build(labels, assessments, colors);
        return new SessionComparison(items, changed, warnings, radar, true);
    }

    public List<ComparedItem> getItems() { return items; }
    public int getSampleSize() { return items.size(); }
    public List<String> getChangedVariables() { return changedVariables; }
    public List<String> getContextWarnings() { return contextWarnings; }
    public SensoryRadarChart getRadarChart() { return radarChart; }
    public boolean isSufficientData() { return sufficientData; }

    private static String safeKey(String s) {
        return s == null || s.trim().isEmpty() ? "__NULL__" : s.trim();
    }
}
