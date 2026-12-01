package com.brewlab;

import com.brewlab.domain.analytics.SensoryRadarChart;
import com.brewlab.domain.analytics.SessionComparison;
import com.brewlab.domain.calc.BrewRatio;
import com.brewlab.domain.calc.BrewTimerEngine;
import com.brewlab.domain.calc.RoastAge;
import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.BrewSession;
import com.brewlab.domain.model.SensoryAssessment;
import com.brewlab.domain.sensory.OriginalFlavorTaxonomy;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas unitarias deterministas de dominio para BrewLab v1.0.0 (Sprints 1, 2 y 3). */
class Sprint3DomainTest {

    @Test
    void ratioRoastAgeAndTimerAreDeterministic() {
        assertEquals("1:16,7", BrewRatio.of(250.0, 15.0).format(Formats.LOCALE));
        assertEquals(BrewRatio.Status.INVALID_DOSE, BrewRatio.of(250.0, 0.0).getStatus());

        LocalDate today = LocalDate.of(2026, 12, 1);
        assertEquals(0, RoastAge.between(today, today).getDays());
        assertTrue(RoastAge.between(today.plusDays(2), today).isFuture());

        Instant start = Instant.parse("2026-12-01T14:00:00Z");
        Instant pausedAt = start.plusSeconds(45);
        long pauseAccum = BrewTimerEngine.computeAccumulatedPauseAfterResume(0L, pausedAt, start.plusSeconds(75));
        assertEquals(30_000L, pauseAccum);
    }

    @Test
    void originalTaxonomyBuildsWheelSectorsWithoutScaDependency() {
        var descriptors = OriginalFlavorTaxonomy.defaultDescriptors();
        assertTrue(descriptors.size() >= 30);
        assertFalse(OriginalFlavorTaxonomy.buildFamilySectors(descriptors).isEmpty());
        assertFalse(OriginalFlavorTaxonomy.buildSubfamilySectors(descriptors).isEmpty());
    }

    @Test
    void radarChartNeverPlotsNullAsZeroAndWarnsOnMixedScales() {
        Instant now = Instant.now();
        SensoryAssessment sparse = new SensoryAssessment(
                "a1", "u1", "l1", "b1", "s1", "Catador", LocalDate.now(), "1-5",
                4.0, null, null, 3.5, null, null, null, null, null, false,
                Collections.emptyList(), null, now, now
        );
        SensoryRadarChart sparseChart = SensoryRadarChart.build(List.of("Parcial"), List.of(sparse), List.of("#85e4e8"));
        assertFalse(sparseChart.isRadarEligible(), "Menos de 3 atributos medidos no debe inventar polígono");

        SensoryAssessment scale5 = new SensoryAssessment(
                "a2", "u1", "l1", "b1", "s1", "Catador", LocalDate.now(), "1-5",
                4.0, 4.2, 4.1, 4.3, 1.5, 3.8, 4.0, 4.2, null, false, Collections.emptyList(), null, now, now
        );
        SensoryAssessment scale10 = new SensoryAssessment(
                "a3", "u1", "l1", "b1", "s2", "Catador", LocalDate.now(), "0-10",
                8.0, 8.2, 8.1, 8.3, 2.5, 7.8, 8.0, 8.2, null, false, Collections.emptyList(), null, now, now
        );
        SensoryRadarChart mixedChart = SensoryRadarChart.build(
                List.of("S1", "S2"), List.of(scale5, scale10), List.of("#edb17c", "#85e4e8"));
        assertFalse(mixedChart.isRadarEligible());
        assertTrue(mixedChart.getWarningMessage().contains("Escalas incompatibles"));
    }

    @Test
    void sessionComparisonDetectsInsufficientDataAndMultipleChangedVariables() {
        SessionComparison insufficient = SessionComparison.build(Collections.emptyList(), Collections.emptyMap());
        assertFalse(insufficient.isSufficientData());
        assertTrue(insufficient.getContextWarnings().get(0).contains("Datos insuficientes"));

        Instant now = Instant.now();
        BrewSession s1 = new BrewSession("s1", "u1", "r1", "lotA", "b1", "w1", Collections.emptyList(),
                BrewSession.STATUS_COMPLETED, now, null, 0L, now.plusSeconds(180),
                "V60", "V60", 15.0, 250.0, 93.0, "24 clics", 165, 195, "[]",
                15.0, 250.0, 93.0, "24 clics", 180, 215.0, null, false, Collections.emptyList(), now, now);
        BrewSession s2 = new BrewSession("s2", "u1", "r2", "lotB", "b2", "w1", Collections.emptyList(),
                BrewSession.STATUS_COMPLETED, now, null, 0L, now.plusSeconds(130),
                "AeroPress", "AeroPress", 14.0, 210.0, 90.0, "20 clics", 105, 135, "[]",
                14.0, 210.0, 90.0, "20 clics", 130, null, null, false, Collections.emptyList(), now, now);

        SessionComparison comp = SessionComparison.build(List.of(s1, s2), Map.of());
        assertTrue(comp.isSufficientData());
        assertTrue(comp.getChangedVariables().size() > 1);
        assertTrue(comp.getContextWarnings().stream().anyMatch(w -> w.contains("distintos lotes de café")));
        assertTrue(comp.getContextWarnings().stream().anyMatch(w -> w.contains("simultáneamente")));
    }
}
