package com.brewlab.features.brew;

import com.brewlab.data.repositories.BrewSessionRepository;
import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.EquipmentRepository;
import com.brewlab.data.repositories.RecipeRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.data.repositories.WaterProfileRepository;
import com.brewlab.domain.Ids;
import com.brewlab.domain.calc.BrewTimerEngine;
import com.brewlab.domain.catalog.BrewMethodCatalog;
import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.BrewEvent;
import com.brewlab.domain.model.BrewSession;
import com.brewlab.domain.model.CoffeeLot;
import com.brewlab.domain.model.Equipment;
import com.brewlab.domain.model.Recipe;
import com.brewlab.domain.model.RecipeStep;
import com.brewlab.domain.model.RoastBatch;
import com.brewlab.domain.model.User;
import com.brewlab.domain.model.WaterProfile;
import com.brewlab.features.ControllerSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Controlador Spring MVC para Preparación Guiada con Cronómetro (HU-12), Registro Real de
 * Parámetros y Observaciones (HU-13) e Historial Cronológico de Sesiones (HU-14).
 */
@Controller
public class BrewAssistantController {

    private final BrewSessionRepository brewSessionRepository;
    private final RecipeRepository recipeRepository;
    private final CoffeeLotRepository coffeeLotRepository;
    private final RoastBatchRepository roastBatchRepository;
    private final EquipmentRepository equipmentRepository;
    private final WaterProfileRepository waterProfileRepository;
    private final Clock clock;
    private final ZoneId zone;

    public BrewAssistantController(BrewSessionRepository brewSessionRepository,
                                   RecipeRepository recipeRepository,
                                   CoffeeLotRepository coffeeLotRepository,
                                   RoastBatchRepository roastBatchRepository,
                                   EquipmentRepository equipmentRepository,
                                   WaterProfileRepository waterProfileRepository,
                                   Clock clock,
                                   ZoneId zone) {
        this.brewSessionRepository = brewSessionRepository;
        this.recipeRepository = recipeRepository;
        this.coffeeLotRepository = coffeeLotRepository;
        this.roastBatchRepository = roastBatchRepository;
        this.equipmentRepository = equipmentRepository;
        this.waterProfileRepository = waterProfileRepository;
        this.clock = clock;
        this.zone = zone;
    }

    @GetMapping("/app/preparacion")
    public String brewAssistant(Authentication authentication,
                                @RequestParam(value = "sessionId", required = false) String rawSessionId,
                                @RequestParam(value = "new", required = false) String rawNew,
                                @RequestParam(value = "recipeId", required = false) String preselectedRecipeId,
                                @RequestParam(value = "coffeeLotId", required = false) String preselectedLotId,
                                @RequestParam(value = "roastBatchId", required = false) String preselectedBatchId,
                                Model model) {
        User user = ControllerSupport.currentUser(authentication);
        Instant now = Instant.now(clock);

        String sessionId = ControllerSupport.trimOrNull(rawSessionId);
        boolean forceNew = "true".equalsIgnoreCase(rawNew) || ControllerSupport.trimOrNull(preselectedRecipeId) != null;

        BrewSession currentSession = null;
        if (sessionId != null) {
            currentSession = brewSessionRepository.findById(user.getId(), sessionId);
        } else if (!forceNew) {
            currentSession = brewSessionRepository.findLatestInProgress(user.getId());
        }

        if (currentSession != null) {
            long elapsedMs = BrewTimerEngine.computeElapsedMs(currentSession, now);
            int elapsedSeconds = (int) Math.round(elapsedMs / 1000.0);
            RecipeStep currentStep = BrewTimerEngine.findCurrentStep(currentSession);
            RecipeStep nextStep = BrewTimerEngine.findNextStep(currentSession);
            Set<Integer> handledOrders = BrewTimerEngine.handledStepOrders(currentSession.getEvents());

            model.addAttribute("brewSession", currentSession);
            model.addAttribute("elapsedMs", Long.valueOf(elapsedMs));
            model.addAttribute("elapsedFormatted", Formats.duration(Integer.valueOf(elapsedSeconds)));
            model.addAttribute("serverNowEpochMs", Long.valueOf(now.toEpochMilli()));
            model.addAttribute("currentStep", currentStep);
            model.addAttribute("nextStep", nextStep);
            model.addAttribute("handledStepOrders", handledOrders);
            model.addAttribute("actionNonce", Ids.newId());

            if (currentSession.getCoffeeLotId() != null) {
                model.addAttribute("sessionLot", coffeeLotRepository.findById(user.getId(), currentSession.getCoffeeLotId()));
            }
            if (currentSession.getRoastBatchId() != null) {
                RoastBatch rb = roastBatchRepository.findById(user.getId(), currentSession.getRoastBatchId());
                model.addAttribute("sessionBatch", rb);
                if (rb != null) {
                    model.addAttribute("sessionBatchAge", rb.ageAt(LocalDate.now(clock)));
                }
            }
        }

        List<Recipe> recipes = recipeRepository.findAllByUser(user.getId());
        List<CoffeeLot> lots = coffeeLotRepository.findAll(user.getId(), null, false);
        List<RoastBatch> batches = roastBatchRepository.findAllByUser(user.getId(), false);
        List<Equipment> equipmentList = equipmentRepository.findAllByUser(user.getId());
        List<WaterProfile> waterProfiles = waterProfileRepository.findAllByUser(user.getId());
        List<BrewSession> history = brewSessionRepository.findAllByUser(user.getId());

        Map<String, CoffeeLot> lotMap = new HashMap<>();
        for (CoffeeLot l : lots) {
            lotMap.put(l.getId(), l);
        }
        Map<String, RoastBatch> batchMap = new HashMap<>();
        for (RoastBatch b : batches) {
            batchMap.put(b.getId(), b);
        }

        model.addAttribute("activeNav", "preparacion");
        model.addAttribute("pageTitle", "Asistente de Preparación — BrewLab Sprint 2");
        model.addAttribute("recipes", recipes);
        model.addAttribute("coffeeLots", lots);
        model.addAttribute("roastBatches", batches);
        model.addAttribute("lotMap", lotMap);
        model.addAttribute("batchMap", batchMap);
        model.addAttribute("equipmentList", equipmentList);
        model.addAttribute("waterProfiles", waterProfiles);
        model.addAttribute("sessionHistory", history);
        model.addAttribute("zoneId", zone);
        model.addAttribute("preselectedRecipeId", ControllerSupport.trimOrNull(preselectedRecipeId));
        model.addAttribute("preselectedLotId", ControllerSupport.trimOrNull(preselectedLotId));
        model.addAttribute("preselectedBatchId", ControllerSupport.trimOrNull(preselectedBatchId));

        return "brew/index";
    }

    @GetMapping("/app/historial")
    public String sessionHistory(Authentication authentication,
                                 @RequestParam(value = "coffeeLotId", required = false) String rawCoffeeLotId,
                                 @RequestParam(value = "method", required = false) String rawMethod,
                                 @RequestParam(value = "status", required = false) String rawStatus,
                                 @RequestParam(value = "q", required = false) String rawQuery,
                                 Model model) {
        User user = ControllerSupport.currentUser(authentication);
        String coffeeLotId = ControllerSupport.trimOrNull(rawCoffeeLotId);
        String method = ControllerSupport.trimOrNull(rawMethod);
        String status = ControllerSupport.trimOrNull(rawStatus);
        String query = ControllerSupport.trimOrNull(rawQuery);

        List<BrewSession> sessions = brewSessionRepository.findFilteredByUser(
                user.getId(), coffeeLotId, method, status, query);
        List<BrewSession> allSessions = brewSessionRepository.findAllByUser(user.getId());
        List<CoffeeLot> lots = coffeeLotRepository.findAll(user.getId(), null, true);
        List<RoastBatch> batches = roastBatchRepository.findAllByUser(user.getId(), true);

        Map<String, CoffeeLot> lotMap = new HashMap<>();
        for (CoffeeLot l : lots) {
            lotMap.put(l.getId(), l);
        }
        Map<String, RoastBatch> batchMap = new HashMap<>();
        for (RoastBatch b : batches) {
            batchMap.put(b.getId(), b);
        }

        Set<String> methods = new LinkedHashSet<>();
        for (BrewMethodCatalog.MethodPreset preset : BrewMethodCatalog.all()) {
            methods.add(preset.getName());
        }
        for (BrewSession s : allSessions) {
            if (s.getPlannedMethod() != null && !s.getPlannedMethod().isBlank()) {
                methods.add(s.getPlannedMethod());
            }
        }

        long completedCount = allSessions.stream().filter(BrewSession::isCompleted).count();
        long inProgressCount = allSessions.stream().filter(BrewSession::isInProgress).count();

        model.addAttribute("activeNav", "historial");
        model.addAttribute("pageTitle", "Historial de Preparaciones — BrewLab Sprint 2");
        model.addAttribute("sessions", sessions);
        model.addAttribute("totalSessionsCount", Integer.valueOf(allSessions.size()));
        model.addAttribute("completedCount", Long.valueOf(completedCount));
        model.addAttribute("inProgressCount", Long.valueOf(inProgressCount));
        model.addAttribute("coffeeLots", lots);
        model.addAttribute("lotMap", lotMap);
        model.addAttribute("batchMap", batchMap);
        model.addAttribute("methods", methods);
        model.addAttribute("filterCoffeeLotId", coffeeLotId);
        model.addAttribute("filterMethod", method);
        model.addAttribute("filterStatus", status);
        model.addAttribute("filterQuery", query);
        model.addAttribute("zoneId", zone);
        return "brew/history";
    }

    @PostMapping("/app/preparacion")
    public String handlePost(Authentication authentication,
                             HttpServletRequest req,
                             HttpServletResponse resp) {
        User user = ControllerSupport.currentUser(authentication);
        String action = ControllerSupport.trimOrNull(req.getParameter("action"));

        if ("createSession".equals(action)) {
            return handleCreateSession(user, req, resp);
        }
        if ("start".equals(action)) {
            return handleStart(user, req);
        }
        if ("pause".equals(action)) {
            return handlePause(user, req);
        }
        if ("resume".equals(action)) {
            return handleResume(user, req);
        }
        if ("completeStep".equals(action) || "skipStep".equals(action)) {
            return handleStepAction(user, req, resp, "skipStep".equals(action));
        }
        if ("completeSession".equals(action)) {
            return handleCompleteSession(user, req, resp);
        }
        if ("cancelSession".equals(action)) {
            return handleCancelSession(user, req, resp);
        }
        if ("correctSession".equals(action)) {
            return handleCorrectSession(user, req, resp);
        }
        return "redirect:/app/preparacion";
    }

    private String handleCreateSession(User user, HttpServletRequest req, HttpServletResponse resp) {
        String recipeId = ControllerSupport.trimOrNull(req.getParameter("recipeId"));
        Recipe recipe = recipeRepository.findById(user.getId(), recipeId);
        if (recipe == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/preparacion?new=true", "error",
                    "Selecciona una receta válida para iniciar la preparación.");
        }

        String coffeeLotId = ControllerSupport.trimOrNull(req.getParameter("coffeeLotId"));
        if (coffeeLotId == null) {
            coffeeLotId = recipe.getCoffeeLotId();
        }
        String roastBatchId = ControllerSupport.trimOrNull(req.getParameter("roastBatchId"));
        if (roastBatchId == null) {
            roastBatchId = recipe.getRoastBatchId();
        }
        if (roastBatchId != null && coffeeLotId == null) {
            RoastBatch rb = roastBatchRepository.findById(user.getId(), roastBatchId);
            if (rb != null) {
                coffeeLotId = rb.getCoffeeLotId();
            }
        }

        String waterProfileId = ControllerSupport.trimOrNull(req.getParameter("waterProfileId"));
        if (waterProfileId == null) {
            waterProfileId = recipe.getWaterProfileId();
        }

        String[] eqArr = req.getParameterValues("equipmentIds");
        List<String> eqIds = eqArr != null ? Arrays.asList(eqArr) : recipe.getEquipmentIds();

        Double actualDoseG = parseOptionalDouble(req.getParameter("actualDoseG"), recipe.getDoseG());
        Double actualTempC = parseOptionalDouble(req.getParameter("actualTemperatureC"), recipe.getTemperatureC());
        String actualGrind = ControllerSupport.trimOrNull(req.getParameter("actualGrindSetting"));
        if (actualGrind == null) {
            actualGrind = recipe.getGrindSetting();
        }

        Instant now = Instant.now(clock);
        String sessionId = Ids.newId();
        String snapshotJson = BrewSession.serializeStepsSnapshot(recipe.getSteps());

        boolean startImmediately = "true".equalsIgnoreCase(req.getParameter("startImmediately"));
        String initialStatus = startImmediately ? BrewSession.STATUS_ACTIVE : BrewSession.STATUS_PREPARED;
        Instant startedAt = startImmediately ? now : null;
        List<BrewEvent> initialEvents = startImmediately
                ? Collections.singletonList(new BrewEvent(
                        Ids.newId(), sessionId, null, null, BrewEvent.TYPE_STARTED,
                        now, 0L, recipe.getWaterG(), null, "START", "Inicio de cronómetro"))
                : Collections.emptyList();

        BrewSession session = new BrewSession(
                sessionId, user.getId(), recipe.getId(), coffeeLotId, roastBatchId, waterProfileId, eqIds,
                initialStatus, startedAt, null, 0L, null,
                recipe.getName(), recipe.getMethod(), recipe.getDoseG(), recipe.getWaterG(),
                recipe.getTemperatureC(), recipe.getGrindSetting(),
                recipe.getTargetTimeMinS(), recipe.getTargetTimeMaxS(),
                snapshotJson,
                actualDoseG, null, actualTempC, actualGrind, null, null,
                ControllerSupport.trimOrNull(req.getParameter("notes")),
                false, initialEvents, now, now
        );

        brewSessionRepository.create(session);
        return ControllerSupport.redirectWithFlash(req, resp, "/app/preparacion?sessionId=" + sessionId,
                "success", startImmediately
                        ? "Sesión iniciada. El cronómetro está corriendo con instantánea inmutable de la receta."
                        : "Sesión preparada con instantánea de la receta. Pulsa «Iniciar cronómetro» al verter.");
    }

    private String handleStart(User user, HttpServletRequest req) {
        String sessionId = ControllerSupport.trimOrNull(req.getParameter("sessionId"));
        String idem = ControllerSupport.trimOrNull(req.getParameter("idempotencyKey"));
        brewSessionRepository.startSession(user.getId(), sessionId, Instant.now(clock), idem);
        return "redirect:/app/preparacion?sessionId=" + sessionId;
    }

    private String handlePause(User user, HttpServletRequest req) {
        String sessionId = ControllerSupport.trimOrNull(req.getParameter("sessionId"));
        String idem = ControllerSupport.trimOrNull(req.getParameter("idempotencyKey"));
        brewSessionRepository.pauseSession(user.getId(), sessionId, Instant.now(clock), idem);
        return "redirect:/app/preparacion?sessionId=" + sessionId;
    }

    private String handleResume(User user, HttpServletRequest req) {
        String sessionId = ControllerSupport.trimOrNull(req.getParameter("sessionId"));
        String idem = ControllerSupport.trimOrNull(req.getParameter("idempotencyKey"));
        brewSessionRepository.resumeSession(user.getId(), sessionId, Instant.now(clock), idem);
        return "redirect:/app/preparacion?sessionId=" + sessionId;
    }

    private String handleStepAction(User user, HttpServletRequest req, HttpServletResponse resp, boolean skipped) {
        String sessionId = ControllerSupport.trimOrNull(req.getParameter("sessionId"));
        BrewSession session = brewSessionRepository.findById(user.getId(), sessionId);
        if (session == null) {
            return "redirect:/app/preparacion";
        }
        if (skipped && !"true".equalsIgnoreCase(req.getParameter("confirmSkip"))) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/preparacion?sessionId=" + sessionId,
                    "warn", "Marca la casilla de confirmación antes de omitir una etapa.");
        }
        RecipeStep currentStep = BrewTimerEngine.findCurrentStep(session);
        if (currentStep == null) {
            return "redirect:/app/preparacion?sessionId=" + sessionId;
        }
        Double actualWater = parseOptionalDouble(req.getParameter("stepActualWaterG"), null);
        String stepNotes = ControllerSupport.trimOrNull(req.getParameter("stepNotes"));
        String idem = ControllerSupport.trimOrNull(req.getParameter("idempotencyKey"));

        brewSessionRepository.recordStepEvent(
                user.getId(), sessionId, currentStep, skipped, actualWater, stepNotes,
                Instant.now(clock), idem
        );
        return "redirect:/app/preparacion?sessionId=" + sessionId;
    }

    private String handleCompleteSession(User user, HttpServletRequest req, HttpServletResponse resp) {
        String sessionId = ControllerSupport.trimOrNull(req.getParameter("sessionId"));
        Double actualDose = parseOptionalDouble(req.getParameter("actualDoseG"), null);
        Double actualWater = parseOptionalDouble(req.getParameter("actualWaterG"), null);
        Double actualTemp = parseOptionalDouble(req.getParameter("actualTemperatureC"), null);
        String actualGrind = ControllerSupport.trimOrNull(req.getParameter("actualGrindSetting"));
        Integer overrideTime = parseOptionalInt(req.getParameter("totalTimeSeconds"));
        Double finalBeverage = parseOptionalDouble(req.getParameter("finalBeverageWeightG"), null);
        String notes = ControllerSupport.trimOrNull(req.getParameter("notes"));
        String idem = ControllerSupport.trimOrNull(req.getParameter("idempotencyKey"));

        brewSessionRepository.completeSession(
                user.getId(), sessionId, actualDose, actualWater, actualTemp, actualGrind,
                overrideTime, finalBeverage, notes, Instant.now(clock), idem
        );
        return ControllerSupport.redirectWithFlash(req, resp, "/app/preparacion?sessionId=" + sessionId,
                "success", "Sesión finalizada y guardada en tu historial cronológico.");
    }

    private String handleCancelSession(User user, HttpServletRequest req, HttpServletResponse resp) {
        String sessionId = ControllerSupport.trimOrNull(req.getParameter("sessionId"));
        String reason = ControllerSupport.trimOrNull(req.getParameter("cancelReason"));
        String idem = ControllerSupport.trimOrNull(req.getParameter("idempotencyKey"));

        brewSessionRepository.cancelSession(user.getId(), sessionId, reason, Instant.now(clock), idem);
        return ControllerSupport.redirectWithFlash(req, resp, "/app/preparacion?sessionId=" + sessionId,
                "info", "Sesión marcada como cancelada.");
    }

    private String handleCorrectSession(User user, HttpServletRequest req, HttpServletResponse resp) {
        String sessionId = ControllerSupport.trimOrNull(req.getParameter("sessionId"));
        Double actualDose = parseOptionalDouble(req.getParameter("actualDoseG"), null);
        Double actualWater = parseOptionalDouble(req.getParameter("actualWaterG"), null);
        Double actualTemp = parseOptionalDouble(req.getParameter("actualTemperatureC"), null);
        String actualGrind = ControllerSupport.trimOrNull(req.getParameter("actualGrindSetting"));
        Integer totalTime = parseOptionalInt(req.getParameter("totalTimeSeconds"));
        Double finalBeverage = parseOptionalDouble(req.getParameter("finalBeverageWeightG"), null);
        String reason = ControllerSupport.trimOrNull(req.getParameter("correctionReason"));
        String idem = ControllerSupport.trimOrNull(req.getParameter("idempotencyKey"));

        brewSessionRepository.recordAuditableCorrection(
                user.getId(), sessionId, actualDose, actualWater, actualTemp, actualGrind,
                totalTime, finalBeverage, reason, Instant.now(clock), idem
        );
        return ControllerSupport.redirectWithFlash(req, resp, "/app/preparacion?sessionId=" + sessionId,
                "info", "Corrección registrada como evento auditable en el historial de la sesión.");
    }

    private static Double parseOptionalDouble(String raw, Double fallback) {
        try {
            Double v = ControllerSupport.parseDoubleOrNull(raw);
            return v != null ? v : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static Integer parseOptionalInt(String raw) {
        try {
            return ControllerSupport.parseIntOrNull(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
