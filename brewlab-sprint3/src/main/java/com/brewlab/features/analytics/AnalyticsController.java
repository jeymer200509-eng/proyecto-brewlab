package com.brewlab.features.analytics;

import com.brewlab.data.repositories.BrewSessionRepository;
import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.EquipmentRepository;
import com.brewlab.data.repositories.RecipeRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.data.repositories.SensoryRepository;
import com.brewlab.domain.analytics.RuleRecommendationEngine;
import com.brewlab.domain.analytics.SessionComparison;
import com.brewlab.domain.model.BrewSession;
import com.brewlab.domain.model.CoffeeLot;
import com.brewlab.domain.model.Equipment;
import com.brewlab.domain.model.Recipe;
import com.brewlab.domain.model.RoastBatch;
import com.brewlab.domain.model.SensoryAssessment;
import com.brewlab.domain.model.User;
import com.brewlab.features.ControllerSupport;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Controlador Spring MVC de Analítica, Gráficos y Comparador de Sesiones ({@code /app/analisis}):
 * cubre HU-17 (gráficos propios de perfil sensorial) y HU-18 (comparación de dos preparaciones
 * del mismo café con advertencias de datos insuficientes o múltiples variables cambiadas).
 */
@Controller
public class AnalyticsController {

    private final BrewSessionRepository brewSessionRepository;
    private final SensoryRepository sensoryRepository;
    private final CoffeeLotRepository coffeeLotRepository;
    private final RoastBatchRepository roastBatchRepository;
    private final RecipeRepository recipeRepository;
    private final EquipmentRepository equipmentRepository;
    private final ZoneId zone;

    public AnalyticsController(BrewSessionRepository brewSessionRepository,
                               SensoryRepository sensoryRepository,
                               CoffeeLotRepository coffeeLotRepository,
                               RoastBatchRepository roastBatchRepository,
                               RecipeRepository recipeRepository,
                               EquipmentRepository equipmentRepository,
                               ZoneId zone) {
        this.brewSessionRepository = brewSessionRepository;
        this.sensoryRepository = sensoryRepository;
        this.coffeeLotRepository = coffeeLotRepository;
        this.roastBatchRepository = roastBatchRepository;
        this.recipeRepository = recipeRepository;
        this.equipmentRepository = equipmentRepository;
        this.zone = zone;
    }

    @GetMapping("/app/analisis")
    public String index(Authentication authentication,
                        @RequestParam(value = "coffeeLotId", required = false) String rawLotId,
                        @RequestParam(value = "roastBatchId", required = false) String rawBatchId,
                        @RequestParam(value = "method", required = false) String rawMethod,
                        @RequestParam(value = "recipeId", required = false) String rawRecipeId,
                        @RequestParam(value = "equipmentId", required = false) String rawEquipmentId,
                        @RequestParam(value = "dateFrom", required = false) String rawDateFrom,
                        @RequestParam(value = "dateTo", required = false) String rawDateTo,
                        HttpServletRequest req,
                        Model model) {
        User user = ControllerSupport.currentUser(authentication);

        String filterLotId = ControllerSupport.trimOrNull(rawLotId);
        String filterBatchId = ControllerSupport.trimOrNull(rawBatchId);
        String filterMethod = ControllerSupport.trimOrNull(rawMethod);
        String filterRecipeId = ControllerSupport.trimOrNull(rawRecipeId);
        String filterEquipmentId = ControllerSupport.trimOrNull(rawEquipmentId);
        LocalDate filterFrom = safeDate(rawDateFrom);
        LocalDate filterTo = safeDate(rawDateTo);

        List<BrewSession> allSessions = brewSessionRepository.findAllByUser(user.getId());
        List<SensoryAssessment> allAssessments = sensoryRepository.findAllByUser(user.getId());
        List<CoffeeLot> lots = coffeeLotRepository.findAll(user.getId(), null, true);
        List<RoastBatch> batches = roastBatchRepository.findAllByUser(user.getId(), true);
        List<Recipe> recipes = recipeRepository.findAllByUser(user.getId());
        List<Equipment> equipmentList = equipmentRepository.findAllByUser(user.getId());

        Map<String, SensoryAssessment> latestAssessmentBySession = new HashMap<>();
        for (SensoryAssessment a : allAssessments) {
            if (a.getBrewSessionId() != null && !latestAssessmentBySession.containsKey(a.getBrewSessionId())) {
                latestAssessmentBySession.put(a.getBrewSessionId(), a);
            }
        }

        Map<String, CoffeeLot> lotMap = new HashMap<>();
        for (CoffeeLot l : lots) lotMap.put(l.getId(), l);
        Map<String, RoastBatch> batchMap = new HashMap<>();
        for (RoastBatch b : batches) batchMap.put(b.getId(), b);

        Set<String> availableMethods = new LinkedHashSet<>();
        List<BrewSession> filteredSessions = new ArrayList<>();
        for (BrewSession s : allSessions) {
            if (s.getPlannedMethod() != null) {
                availableMethods.add(s.getPlannedMethod());
            }
            if (filterLotId != null && !filterLotId.equals(s.getCoffeeLotId())) continue;
            if (filterBatchId != null && !filterBatchId.equals(s.getRoastBatchId())) continue;
            if (filterMethod != null && !filterMethod.equalsIgnoreCase(s.getPlannedMethod())) continue;
            if (filterRecipeId != null && !filterRecipeId.equals(s.getRecipeId())) continue;
            if (filterEquipmentId != null && !s.getEquipmentIds().contains(filterEquipmentId)) continue;
            if (s.getCreatedAt() != null) {
                LocalDate sessionDate = s.getCreatedAt().atZone(zone).toLocalDate();
                if (filterFrom != null && sessionDate.isBefore(filterFrom)) continue;
                if (filterTo != null && sessionDate.isAfter(filterTo)) continue;
            }
            filteredSessions.add(s);
        }

        String[] compareIdArr = req.getParameterValues("compareId");
        Set<String> selectedCompareIds = new LinkedHashSet<>();
        if (compareIdArr != null && compareIdArr.length > 0) {
            selectedCompareIds.addAll(Arrays.asList(compareIdArr));
        } else {
            // Por defecto intenta seleccionar 2 sesiones del mismo café si existen
            List<BrewSession> sameCoffeePair = findSameCoffeePair(filteredSessions);
            if (sameCoffeePair.size() == 2) {
                selectedCompareIds.add(sameCoffeePair.get(0).getId());
                selectedCompareIds.add(sameCoffeePair.get(1).getId());
            } else if (filteredSessions.size() >= 2) {
                selectedCompareIds.add(filteredSessions.get(0).getId());
                selectedCompareIds.add(filteredSessions.get(1).getId());
            }
        }

        List<BrewSession> comparedSessions = new ArrayList<>();
        for (BrewSession s : allSessions) {
            if (selectedCompareIds.contains(s.getId())) {
                comparedSessions.add(s);
            }
        }

        SessionComparison comparison = SessionComparison.build(comparedSessions, latestAssessmentBySession);

        Map<String, List<RuleRecommendationEngine.RuleSuggestion>> suggestionsBySession = new HashMap<>();
        for (BrewSession cs : comparedSessions) {
            suggestionsBySession.put(cs.getId(),
                    RuleRecommendationEngine.evaluate(cs, latestAssessmentBySession.get(cs.getId())));
        }

        model.addAttribute("activeNav", "analisis");
        model.addAttribute("pageTitle", "Analítica y Comparador de Sesiones — BrewLab");
        model.addAttribute("filteredSessions", filteredSessions);
        model.addAttribute("totalSessionCount", Integer.valueOf(allSessions.size()));
        model.addAttribute("selectedCompareIds", selectedCompareIds);
        model.addAttribute("comparison", comparison);
        model.addAttribute("latestAssessmentBySession", latestAssessmentBySession);
        model.addAttribute("suggestionsBySession", suggestionsBySession);
        model.addAttribute("coffeeLots", lots);
        model.addAttribute("roastBatches", batches);
        model.addAttribute("recipes", recipes);
        model.addAttribute("equipmentList", equipmentList);
        model.addAttribute("availableMethods", availableMethods);
        model.addAttribute("lotMap", lotMap);
        model.addAttribute("batchMap", batchMap);
        model.addAttribute("zoneId", zone);
        model.addAttribute("filterLotId", filterLotId);
        model.addAttribute("filterBatchId", filterBatchId);
        model.addAttribute("filterMethod", filterMethod);
        model.addAttribute("filterRecipeId", filterRecipeId);
        model.addAttribute("filterEquipmentId", filterEquipmentId);
        model.addAttribute("filterDateFrom", rawDateFrom);
        model.addAttribute("filterDateTo", rawDateTo);
        return "analytics/index";
    }

    private static List<BrewSession> findSameCoffeePair(List<BrewSession> sessions) {
        Map<String, BrewSession> firstByLot = new HashMap<>();
        for (BrewSession s : sessions) {
            if (s.getCoffeeLotId() == null) continue;
            if (firstByLot.containsKey(s.getCoffeeLotId())) {
                return List.of(firstByLot.get(s.getCoffeeLotId()), s);
            }
            firstByLot.put(s.getCoffeeLotId(), s);
        }
        return List.of();
    }

    private static LocalDate safeDate(String raw) {
        try {
            return ControllerSupport.parseDateOrNull(raw);
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
