package com.brewlab;

import com.brewlab.domain.calc.BrewRatio;
import com.brewlab.domain.calc.BrewTimerEngine;
import com.brewlab.domain.calc.RoastAge;
import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.BrewSession;
import com.brewlab.domain.model.Recipe;
import com.brewlab.domain.model.RecipeStep;
import com.brewlab.domain.validation.RecipeValidators;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas unitarias deterministas de dominio para Sprint 1 y Sprint 2. */
class Sprint2DomainCalcTest {

    @Test
    void brewRatioCalculatesDeterministicallyAndBlocksInvalidDose() {
        BrewRatio ok = BrewRatio.of(250.0, 15.0);
        assertEquals(BrewRatio.Status.OK, ok.getStatus());
        assertEquals("1:16,7", ok.format(Formats.LOCALE));

        BrewRatio zeroDose = BrewRatio.of(250.0, 0.0);
        assertEquals(BrewRatio.Status.INVALID_DOSE, zeroDose.getStatus());
        assertNull(zeroDose.getValue());

        BrewRatio missing = BrewRatio.of(null, 15.0);
        assertEquals(BrewRatio.Status.MISSING_DATA, missing.getStatus());
        assertNull(missing.format(Formats.LOCALE));
    }

    @Test
    void roastAgeHandlesTodayPastAndFutureDates() {
        LocalDate today = LocalDate.of(2026, 11, 23);
        assertEquals(0, RoastAge.between(today, today).getDays());
        assertEquals(9, RoastAge.between(today.minusDays(9), today).getDays());
        RoastAge future = RoastAge.between(today.plusDays(2), today);
        assertEquals(RoastAge.Status.FUTURE_DATE, future.getStatus());
        assertTrue(future.isFuture());
    }

    @Test
    void recipeCoherenceDetectsDecreasingCumulativeWaterAndSumMismatch() {
        RecipeStep s1 = new RecipeStep("1", "r1", 1, "Preinfusión", "Verter 100 g", 0, 45, 100.0, 100.0, 5);
        RecipeStep s2 = new RecipeStep("2", "r1", 2, "Segundo", "Verter 80 g", 30, 45, 80.0, 90.0, 5);
        Recipe r = new Recipe("r1", "u1", "Prueba incoherente", "V60", null, null,
                15.0, 250.0, 93.0, "24 clics", 165, 195,
                Collections.emptyList(), null, null, 1, false, List.of(s1, s2),
                Instant.now(), Instant.now());

        List<String> warnings = RecipeValidators.inspectCoherenceWarnings(r);
        assertFalse(warnings.isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("agua acumulada disminuye")));
        assertTrue(warnings.stream().anyMatch(w -> w.contains("suma del agua por paso")));
    }

    @Test
    void timerEngineExcludesPausedDurationAndRecoversAcrossReload() {
        Instant start = Instant.parse("2026-11-23T15:00:00Z");
        Instant pauseAt = start.plusSeconds(40);
        Instant resumeAt = start.plusSeconds(70); // 30s paused
        Instant checkAt = start.plusSeconds(100); // 70s net elapsed

        BrewSession paused = new BrewSession(
                "s1", "u1", "r1", null, null, null, Collections.emptyList(),
                BrewSession.STATUS_PAUSED, start, pauseAt, 0L, null,
                "V60", "V60", 15.0, 250.0, 93.0, "24 clics", 165, 195, "[]",
                15.0, null, 93.0, "24 clics", null, null, null, false,
                Collections.emptyList(), start, pauseAt
        );
        // Mientras está pausada, el tiempo queda congelado en 40 s aunque pase tiempo real
        assertEquals(40_000L, BrewTimerEngine.computeElapsedMs(paused, resumeAt));

        long accumPause = BrewTimerEngine.computeAccumulatedPauseAfterResume(0L, pauseAt, resumeAt);
        assertEquals(30_000L, accumPause);

        BrewSession resumed = new BrewSession(
                "s1", "u1", "r1", null, null, null, Collections.emptyList(),
                BrewSession.STATUS_ACTIVE, start, null, accumPause, null,
                "V60", "V60", 15.0, 250.0, 93.0, "24 clics", 165, 195, "[]",
                15.0, null, 93.0, "24 clics", null, null, null, false,
                Collections.emptyList(), start, resumeAt
        );
        assertEquals(70_000L, BrewTimerEngine.computeElapsedMs(resumed, checkAt));
    }
}
