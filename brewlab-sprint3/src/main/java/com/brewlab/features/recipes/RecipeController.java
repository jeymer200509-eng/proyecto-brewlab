package com.brewlab.features.recipes;

import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.EquipmentRepository;
import com.brewlab.data.repositories.RecipeRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.data.repositories.WaterProfileRepository;
import com.brewlab.domain.Ids;
import com.brewlab.domain.calc.BrewRatio;
import com.brewlab.domain.catalog.BrewMethodCatalog;
import com.brewlab.domain.model.CoffeeLot;
import com.brewlab.domain.model.Equipment;
import com.brewlab.domain.model.Recipe;
import com.brewlab.domain.model.RecipeStep;
import com.brewlab.domain.model.RoastBatch;
import com.brewlab.domain.model.User;
import com.brewlab.domain.model.WaterProfile;
import com.brewlab.domain.validation.FieldErrors;
import com.brewlab.domain.validation.RecipeValidators;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador Spring MVC para Catálogo de Métodos (HU-09), Constructor de Recetas (HU-10)
 * y Secuencias de Vertido Ordenadas (HU-11).
 */
@Controller
public class RecipeController {

    private final RecipeRepository recipeRepository;
    private final CoffeeLotRepository coffeeLotRepository;
    private final RoastBatchRepository roastBatchRepository;
    private final EquipmentRepository equipmentRepository;
    private final WaterProfileRepository waterProfileRepository;
    private final Clock clock;

    public RecipeController(RecipeRepository recipeRepository,
                            CoffeeLotRepository coffeeLotRepository,
                            RoastBatchRepository roastBatchRepository,
                            EquipmentRepository equipmentRepository,
                            WaterProfileRepository waterProfileRepository,
                            Clock clock) {
        this.recipeRepository = recipeRepository;
        this.coffeeLotRepository = coffeeLotRepository;
        this.roastBatchRepository = roastBatchRepository;
        this.equipmentRepository = equipmentRepository;
        this.waterProfileRepository = waterProfileRepository;
        this.clock = clock;
    }

    @GetMapping("/app/recetas")
    public String listRecipes(Authentication authentication,
                              @RequestParam(value = "preset", required = false) String presetCode,
                              @RequestParam(value = "coffeeLotId", required = false) String coffeeLotId,
                              @RequestParam(value = "roastBatchId", required = false) String roastBatchId,
                              Model model) {
        User user = ControllerSupport.currentUser(authentication);
        if (!model.containsAttribute("editRecipe")) {
            BrewMethodCatalog.MethodPreset preset = BrewMethodCatalog.findByCode(presetCode);
            if (preset != null || coffeeLotId != null || roastBatchId != null) {
                Recipe prefill = new Recipe(
                        null, user.getId(),
                        preset != null ? preset.getName() + " Personalizada" : null,
                        preset != null ? preset.getName() : "V60",
                        ControllerSupport.trimOrNull(coffeeLotId),
                        ControllerSupport.trimOrNull(roastBatchId),
                        preset != null ? Double.valueOf(preset.getBaseDoseG()) : Double.valueOf(15.0),
                        preset != null ? Double.valueOf(preset.getBaseWaterG()) : Double.valueOf(250.0),
                        preset != null ? Double.valueOf(preset.getBaseTempC()) : null,
                        preset != null ? preset.getGrindGuide() : null,
                        preset != null ? Integer.valueOf(preset.getTargetTimeMinS()) : null,
                        preset != null ? Integer.valueOf(preset.getTargetTimeMaxS()) : null,
                        Collections.emptyList(), null, null, 1, false, Collections.emptyList(), null, null
                );
                model.addAttribute("editRecipe", prefill);
            }
        }
        populateListModel(user, model);
        return "recipes/list";
    }

    private void populateListModel(User user, Model model) {
        List<Recipe> recipes = recipeRepository.findAllByUser(user.getId());
        List<CoffeeLot> lots = coffeeLotRepository.findAll(user.getId(), null, false);
        List<RoastBatch> batches = roastBatchRepository.findAllByUser(user.getId(), false);
        List<Equipment> equipmentList = equipmentRepository.findAllByUser(user.getId());
        List<WaterProfile> waterProfiles = waterProfileRepository.findAllByUser(user.getId());

        Map<String, List<String>> warningsByRecipe = new HashMap<>();
        for (Recipe r : recipes) {
            warningsByRecipe.put(r.getId(), RecipeValidators.inspectCoherenceWarnings(r));
        }

        Map<String, CoffeeLot> lotMap = new HashMap<>();
        for (CoffeeLot l : lots) {
            lotMap.put(l.getId(), l);
        }

        List<Equipment> userDrippers = equipmentList.stream()
                .filter(e -> "dripper".equalsIgnoreCase(e.getType()))
                .toList();

        model.addAttribute("activeNav", "recetas");
        model.addAttribute("pageTitle", "Recetas y Métodos — BrewLab Sprint 2");
        model.addAttribute("methodCatalog", BrewMethodCatalog.all());
        model.addAttribute("userDrippers", userDrippers);
        model.addAttribute("recipes", recipes);
        model.addAttribute("warningsByRecipe", warningsByRecipe);
        model.addAttribute("coffeeLots", lots);
        model.addAttribute("lotMap", lotMap);
        model.addAttribute("roastBatches", batches);
        model.addAttribute("equipmentList", equipmentList);
        model.addAttribute("waterProfiles", waterProfiles);
        model.addAttribute("ratioFormula", BrewRatio.FORMULA);
    }

    @GetMapping("/app/recetas/detalle")
    public String recipeDetail(Authentication authentication,
                               @RequestParam(value = "id", required = false) String rawId,
                               @RequestParam(value = "editStepId", required = false) String rawEditStepId,
                               HttpServletRequest req,
                               HttpServletResponse resp,
                               Model model) {
        User user = ControllerSupport.currentUser(authentication);
        String id = ControllerSupport.trimOrNull(rawId);
        Recipe recipe = recipeRepository.findById(user.getId(), id);
        if (recipe == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas", "error",
                    "Receta no encontrada o sin acceso.");
        }
        populateDetailModel(user, recipe, ControllerSupport.trimOrNull(rawEditStepId), model);
        return "recipes/detail";
    }

    private void populateDetailModel(User user, Recipe recipe, String editStepId, Model model) {
        List<CoffeeLot> lots = coffeeLotRepository.findAll(user.getId(), null, true);
        List<RoastBatch> batches = roastBatchRepository.findAllByUser(user.getId(), true);
        List<Equipment> equipmentList = equipmentRepository.findAllByUser(user.getId());
        List<WaterProfile> waterProfiles = waterProfileRepository.findAllByUser(user.getId());

        if (editStepId != null && !model.containsAttribute("editStep")) {
            for (RecipeStep s : recipe.getSteps()) {
                if (s.getId().equals(editStepId)) {
                    model.addAttribute("editStep", s);
                    break;
                }
            }
        }

        CoffeeLot linkedLot = recipe.getCoffeeLotId() != null
                ? coffeeLotRepository.findById(user.getId(), recipe.getCoffeeLotId())
                : null;
        RoastBatch linkedBatch = recipe.getRoastBatchId() != null
                ? roastBatchRepository.findById(user.getId(), recipe.getRoastBatchId())
                : null;

        model.addAttribute("activeNav", "recetas");
        model.addAttribute("pageTitle", recipe.getName() + " — Editor de Receta");
        model.addAttribute("recipe", recipe);
        model.addAttribute("linkedLot", linkedLot);
        model.addAttribute("linkedBatch", linkedBatch);
        model.addAttribute("coherenceWarnings", RecipeValidators.inspectCoherenceWarnings(recipe));
        model.addAttribute("coffeeLots", lots);
        model.addAttribute("roastBatches", batches);
        model.addAttribute("equipmentList", equipmentList);
        model.addAttribute("waterProfiles", waterProfiles);
        model.addAttribute("methodCatalog", BrewMethodCatalog.all());
        model.addAttribute("ratioFormula", BrewRatio.FORMULA);
    }

    @PostMapping("/app/recetas")
    public String handlePost(Authentication authentication,
                             HttpServletRequest req,
                             HttpServletResponse resp,
                             Model model) {
        User user = ControllerSupport.currentUser(authentication);
        String action = ControllerSupport.trimOrNull(req.getParameter("action"));

        if ("saveRecipe".equals(action)) {
            return handleSaveRecipe(user, req, resp, model);
        }
        if ("duplicateRecipe".equals(action)) {
            return handleDuplicateRecipe(user, req, resp);
        }
        if ("deleteRecipe".equals(action)) {
            return handleDeleteRecipe(user, req, resp);
        }
        if ("createFromPreset".equals(action)) {
            return handleCreateFromPreset(user, req, resp);
        }
        if ("saveStep".equals(action)) {
            return handleSaveStep(user, req, resp, model);
        }
        if ("deleteStep".equals(action)) {
            return handleDeleteStep(user, req, resp);
        }
        if ("duplicateStep".equals(action)) {
            return handleDuplicateStep(user, req, resp);
        }
        if ("moveStepUp".equals(action) || "moveStepDown".equals(action)) {
            return handleMoveStep(user, req, resp, "moveStepUp".equals(action) ? -1 : 1);
        }
        return "redirect:/app/recetas";
    }

    private String handleSaveRecipe(User user, HttpServletRequest req, HttpServletResponse resp, Model model) {
        Instant now = Instant.now(clock);
        String id = ControllerSupport.trimOrNull(req.getParameter("id"));
        Recipe existing = id != null ? recipeRepository.findById(user.getId(), id) : null;

        FieldErrors errors = new FieldErrors();
        Double doseG = parseDouble(req, "doseG", errors, "Dosis de café inválida.");
        Double waterG = parseDouble(req, "waterG", errors, "Agua total inválida.");
        Double tempC = parseDouble(req, "temperatureC", errors, "Temperatura inválida.");
        Integer timeMin = parseInt(req, "targetTimeMinS", errors, "Tiempo mínimo inválido.");
        Integer timeMax = parseInt(req, "targetTimeMaxS", errors, "Tiempo máximo inválido.");

        String[] eqArr = req.getParameterValues("equipmentIds");
        List<String> eqIds = eqArr != null ? Arrays.asList(eqArr) : Collections.emptyList();

        Recipe candidate = new Recipe(
                existing != null ? existing.getId() : Ids.newId(),
                user.getId(),
                ControllerSupport.trimOrNull(req.getParameter("name")),
                ControllerSupport.trimOrNull(req.getParameter("method")),
                ControllerSupport.trimOrNull(req.getParameter("coffeeLotId")),
                ControllerSupport.trimOrNull(req.getParameter("roastBatchId")),
                doseG,
                waterG,
                tempC,
                ControllerSupport.trimOrNull(req.getParameter("grindSetting")),
                timeMin,
                timeMax,
                eqIds,
                ControllerSupport.trimOrNull(req.getParameter("waterProfileId")),
                ControllerSupport.trimOrNull(req.getParameter("notes")),
                existing != null ? existing.getVersion() : 1,
                existing != null && existing.isDemo(),
                existing != null ? existing.getSteps() : Collections.emptyList(),
                existing != null ? existing.getCreatedAt() : now,
                now
        );

        FieldErrors domainErrors = RecipeValidators.validateRecipe(candidate);
        for (Map.Entry<String, String> e : domainErrors.asMap().entrySet()) {
            errors.add(e.getKey(), e.getValue());
        }

        if (!errors.isEmpty()) {
            model.addAttribute("recipeErrors", errors.asMap());
            model.addAttribute("editRecipe", candidate);
            if (existing != null) {
                populateDetailModel(user, existing, null, model);
                return "recipes/detail";
            }
            populateListModel(user, model);
            return "recipes/list";
        }

        if (existing == null) {
            recipeRepository.create(candidate);
            return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas/detalle?id=" + candidate.getId(),
                    "success", "Receta creada (ratio calculado " + candidate.getRatioDisplay() + "). Agrega los pasos de vertido.");
        }
        recipeRepository.updateHeaderAndEquipment(candidate);
        return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas/detalle?id=" + candidate.getId(),
                "success", "Parámetros previstos de la receta actualizados (ratio " + candidate.getRatioDisplay() + ").");
    }

    private String handleDuplicateRecipe(User user, HttpServletRequest req, HttpServletResponse resp) {
        String id = ControllerSupport.trimOrNull(req.getParameter("id"));
        Recipe copy = recipeRepository.duplicate(user.getId(), id, Instant.now(clock));
        if (copy == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas", "error",
                    "No se encontró la receta a duplicar.");
        }
        return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas/detalle?id=" + copy.getId(),
                "success", "Receta duplicada con nuevo ID (" + copy.getName() + ").");
    }

    private String handleDeleteRecipe(User user, HttpServletRequest req, HttpServletResponse resp) {
        String id = ControllerSupport.trimOrNull(req.getParameter("id"));
        if (id != null) {
            recipeRepository.delete(user.getId(), id);
        }
        return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas", "info", "Receta eliminada.");
    }

    private String handleCreateFromPreset(User user, HttpServletRequest req, HttpServletResponse resp) {
        String code = ControllerSupport.trimOrNull(req.getParameter("presetCode"));
        BrewMethodCatalog.MethodPreset preset = BrewMethodCatalog.findByCode(code);
        if (preset == null) {
            preset = BrewMethodCatalog.findByCode("v60");
        }
        Instant now = Instant.now(clock);
        String recipeId = Ids.newId();
        List<RecipeStep> steps = preset.instantiateSteps(recipeId);
        Recipe recipe = new Recipe(
                recipeId, user.getId(),
                preset.getName() + " Base " + preset.getDoseDisplay() + " / " + preset.getWaterDisplay() + " (Editable)",
                preset.getName(),
                ControllerSupport.trimOrNull(req.getParameter("coffeeLotId")),
                ControllerSupport.trimOrNull(req.getParameter("roastBatchId")),
                Double.valueOf(preset.getBaseDoseG()),
                Double.valueOf(preset.getBaseWaterG()),
                Double.valueOf(preset.getBaseTempC()),
                preset.getGrindGuide(),
                Integer.valueOf(preset.getTargetTimeMinS()),
                Integer.valueOf(preset.getTargetTimeMaxS()),
                Collections.emptyList(),
                null,
                "Punto de partida ilustrativo del catálogo de métodos (HU-09). Ajusta según el café y tu molino.",
                1, false, steps, now, now
        );
        recipeRepository.create(recipe);
        return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas/detalle?id=" + recipeId,
                "success", "Plantilla editable " + preset.getName() + " (" + preset.getRatioDisplay()
                        + ") creada con " + steps.size() + " pasos temporizados.");
    }

    private String handleSaveStep(User user, HttpServletRequest req, HttpServletResponse resp, Model model) {
        String recipeId = ControllerSupport.trimOrNull(req.getParameter("recipeId"));
        Recipe recipe = recipeRepository.findById(user.getId(), recipeId);
        if (recipe == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas", "error", "Receta no encontrada.");
        }

        FieldErrors errors = new FieldErrors();
        Integer startS = parseInt(req, "startSeconds", errors, "Inicio (s) inválido.");
        Integer durS = parseInt(req, "durationSeconds", errors, "Duración (s) inválida.");
        Double waterDose = parseDouble(req, "waterDoseG", errors, "Agua del paso inválida.");
        Double cumWater = parseDouble(req, "cumulativeWaterG", errors, "Agua acumulada inválida.");
        Integer tolS = parseInt(req, "toleranceSeconds", errors, "Tolerancia inválida.");

        String stepId = ControllerSupport.trimOrNull(req.getParameter("stepId"));
        RecipeStep step = new RecipeStep(
                stepId != null ? stepId : Ids.newId(),
                recipeId,
                recipe.getSteps().size() + 1,
                ControllerSupport.trimOrNull(req.getParameter("title")),
                ControllerSupport.trimOrNull(req.getParameter("instruction")),
                startS != null ? startS.intValue() : -1,
                durS,
                waterDose,
                cumWater,
                tolS
        );

        FieldErrors domainErrors = RecipeValidators.validateStep(step);
        for (Map.Entry<String, String> e : domainErrors.asMap().entrySet()) {
            errors.add(e.getKey(), e.getValue());
        }

        if (!errors.isEmpty()) {
            model.addAttribute("stepErrors", errors.asMap());
            model.addAttribute("editStep", step);
            populateDetailModel(user, recipe, null, model);
            return "recipes/detail";
        }

        recipeRepository.saveStep(user.getId(), recipeId, step, Instant.now(clock));
        return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas/detalle?id=" + recipeId + "#pasos-receta",
                "success", "Paso de vertido guardado.");
    }

    private String handleDeleteStep(User user, HttpServletRequest req, HttpServletResponse resp) {
        String recipeId = ControllerSupport.trimOrNull(req.getParameter("recipeId"));
        String stepId = ControllerSupport.trimOrNull(req.getParameter("stepId"));
        recipeRepository.deleteStep(user.getId(), recipeId, stepId, Instant.now(clock));
        return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas/detalle?id=" + recipeId + "#pasos-receta",
                "info", "Paso eliminado y numeración actualizada.");
    }

    private String handleDuplicateStep(User user, HttpServletRequest req, HttpServletResponse resp) {
        String recipeId = ControllerSupport.trimOrNull(req.getParameter("recipeId"));
        String stepId = ControllerSupport.trimOrNull(req.getParameter("stepId"));
        recipeRepository.duplicateStep(user.getId(), recipeId, stepId, Instant.now(clock));
        return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas/detalle?id=" + recipeId + "#pasos-receta",
                "success", "Paso duplicado.");
    }

    private String handleMoveStep(User user, HttpServletRequest req, HttpServletResponse resp, int delta) {
        String recipeId = ControllerSupport.trimOrNull(req.getParameter("recipeId"));
        String stepId = ControllerSupport.trimOrNull(req.getParameter("stepId"));
        recipeRepository.moveStep(user.getId(), recipeId, stepId, delta, Instant.now(clock));
        return ControllerSupport.redirectWithFlash(req, resp, "/app/recetas/detalle?id=" + recipeId + "#pasos-receta",
                "info", "Orden de pasos actualizado.");
    }

    private static Double parseDouble(HttpServletRequest req, String name, FieldErrors errors, String msg) {
        try {
            return ControllerSupport.parseDoubleOrNull(req.getParameter(name));
        } catch (NumberFormatException e) {
            errors.add(name, msg);
            return null;
        }
    }

    private static Integer parseInt(HttpServletRequest req, String name, FieldErrors errors, String msg) {
        try {
            return ControllerSupport.parseIntOrNull(req.getParameter(name));
        } catch (NumberFormatException e) {
            errors.add(name, msg);
            return null;
        }
    }
}
