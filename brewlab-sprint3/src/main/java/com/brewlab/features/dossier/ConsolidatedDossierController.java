package com.brewlab.features.dossier;

import com.brewlab.data.repositories.BrewSessionRepository;
import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.RecipeRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.data.repositories.SensoryRepository;
import com.brewlab.domain.analytics.SensoryRadarChart;
import com.brewlab.domain.calc.RoastAge;
import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.BrewSession;
import com.brewlab.domain.model.CoffeeLot;
import com.brewlab.domain.model.Recipe;
import com.brewlab.domain.model.RoastBatch;
import com.brewlab.domain.model.SensoryAssessment;
import com.brewlab.domain.model.User;
import com.brewlab.features.ControllerSupport;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador Spring MVC de la Ficha Consolidada ({@code /app/ficha}, HU-19):
 * reúne en una sola vista trazable el lote de café, sus tostiones con edad calculada,
 * las recetas asociadas, las sesiones de preparación y las evaluaciones sensoriales.
 */
@Controller
public class ConsolidatedDossierController {

    public static final class BatchRow {
        private final RoastBatch batch;
        private final RoastAge age;

        public BatchRow(RoastBatch batch, RoastAge age) {
            this.batch = batch;
            this.age = age;
        }

        public RoastBatch getBatch() { return batch; }
        public RoastAge getAge() { return age; }
    }

    private final CoffeeLotRepository coffeeLotRepository;
    private final RoastBatchRepository roastBatchRepository;
    private final RecipeRepository recipeRepository;
    private final BrewSessionRepository brewSessionRepository;
    private final SensoryRepository sensoryRepository;
    private final Clock clock;
    private final ZoneId zone;

    public ConsolidatedDossierController(CoffeeLotRepository coffeeLotRepository,
                                         RoastBatchRepository roastBatchRepository,
                                         RecipeRepository recipeRepository,
                                         BrewSessionRepository brewSessionRepository,
                                         SensoryRepository sensoryRepository,
                                         Clock clock,
                                         ZoneId zone) {
        this.coffeeLotRepository = coffeeLotRepository;
        this.roastBatchRepository = roastBatchRepository;
        this.recipeRepository = recipeRepository;
        this.brewSessionRepository = brewSessionRepository;
        this.sensoryRepository = sensoryRepository;
        this.clock = clock;
        this.zone = zone;
    }

    @GetMapping("/app/ficha")
    public String dossier(Authentication authentication,
                          @RequestParam(value = "coffeeLotId", required = false) String rawLotId,
                          Model model) {
        User user = ControllerSupport.currentUser(authentication);
        List<CoffeeLot> allLots = coffeeLotRepository.findAll(user.getId(), null, true);

        String selectedLotId = ControllerSupport.trimOrNull(rawLotId);
        CoffeeLot selectedLot = null;
        if (selectedLotId != null) {
            selectedLot = coffeeLotRepository.findById(user.getId(), selectedLotId);
        }
        if (selectedLot == null && !allLots.isEmpty()) {
            selectedLot = allLots.get(0);
        }

        LocalDate today = LocalDate.now(clock);
        model.addAttribute("activeNav", "ficha");
        model.addAttribute("pageTitle", "Ficha Consolidada — BrewLab");
        model.addAttribute("allLots", allLots);
        model.addAttribute("selectedLot", selectedLot);
        model.addAttribute("todayFormatted", Formats.date(today));
        model.addAttribute("zoneId", zone);

        if (selectedLot != null) {
            String lotId = selectedLot.getId();
            List<RoastBatch> rawBatches = roastBatchRepository.findByCoffeeLot(user.getId(), lotId, true);
            List<BatchRow> batchRows = new ArrayList<>();
            Map<String, RoastBatch> batchMap = new HashMap<>();
            for (RoastBatch b : rawBatches) {
                batchRows.add(new BatchRow(b, b.ageAt(today)));
                batchMap.put(b.getId(), b);
            }

            List<Recipe> linkedRecipes = recipeRepository.findAllByUser(user.getId()).stream()
                    .filter(r -> lotId.equals(r.getCoffeeLotId()))
                    .toList();

            List<BrewSession> linkedSessions = brewSessionRepository.findFilteredByUser(
                    user.getId(), lotId, null, null, null);

            List<SensoryAssessment> linkedAssessments = sensoryRepository.findByCoffeeLotId(user.getId(), lotId);
            Map<String, SensoryAssessment> assessmentBySession = new HashMap<>();
            for (SensoryAssessment a : linkedAssessments) {
                if (a.getBrewSessionId() != null && !assessmentBySession.containsKey(a.getBrewSessionId())) {
                    assessmentBySession.put(a.getBrewSessionId(), a);
                }
            }

            List<String> chartLabels = new ArrayList<>();
            List<String> chartColors = List.of("#edb17c", "#85e4e8", "#7bd389", "#d9779b");
            for (int i = 0; i < linkedAssessments.size(); i++) {
                SensoryAssessment a = linkedAssessments.get(i);
                chartLabels.add("Catación #" + (i + 1) + " (" + a.getAssessedOnDisplay() + ")");
            }
            SensoryRadarChart radarChart = linkedAssessments.isEmpty()
                    ? SensoryRadarChart.build(Collections.emptyList(), Collections.emptyList(), Collections.emptyList())
                    : SensoryRadarChart.build(
                            chartLabels.subList(0, Math.min(4, chartLabels.size())),
                            linkedAssessments.subList(0, Math.min(4, linkedAssessments.size())),
                            chartColors);

            model.addAttribute("batchRows", batchRows);
            model.addAttribute("batchMap", batchMap);
            model.addAttribute("linkedRecipes", linkedRecipes);
            model.addAttribute("linkedSessions", linkedSessions);
            model.addAttribute("linkedAssessments", linkedAssessments);
            model.addAttribute("assessmentBySession", assessmentBySession);
            model.addAttribute("radarChart", radarChart);
        }

        return "dossier/index";
    }
}
