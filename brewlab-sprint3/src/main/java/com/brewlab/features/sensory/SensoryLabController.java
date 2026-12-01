package com.brewlab.features.sensory;

import com.brewlab.data.repositories.BrewSessionRepository;
import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.data.repositories.SensoryRepository;
import com.brewlab.domain.Ids;
import com.brewlab.domain.analytics.SensoryRadarChart;
import com.brewlab.domain.model.AssessmentDescriptor;
import com.brewlab.domain.model.BrewSession;
import com.brewlab.domain.model.CoffeeLot;
import com.brewlab.domain.model.PreferenceRecord;
import com.brewlab.domain.model.RoastBatch;
import com.brewlab.domain.model.SensoryAssessment;
import com.brewlab.domain.model.SensoryDescriptor;
import com.brewlab.domain.model.User;
import com.brewlab.domain.sensory.OriginalFlavorTaxonomy;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador Spring MVC de Sensory Lab y Flavor Explorer ({@code /app/catacion}):
 * evaluaciones sensoriales descriptivas con preferencia afectiva separada (HU-15),
 * rueda/explorador jerárquico propio (HU-16) y gráficos de perfil sensorial (HU-17).
 */
@Controller
public class SensoryLabController {

    private final SensoryRepository sensoryRepository;
    private final CoffeeLotRepository coffeeLotRepository;
    private final RoastBatchRepository roastBatchRepository;
    private final BrewSessionRepository brewSessionRepository;
    private final Clock clock;

    public SensoryLabController(SensoryRepository sensoryRepository,
                                CoffeeLotRepository coffeeLotRepository,
                                RoastBatchRepository roastBatchRepository,
                                BrewSessionRepository brewSessionRepository,
                                Clock clock) {
        this.sensoryRepository = sensoryRepository;
        this.coffeeLotRepository = coffeeLotRepository;
        this.roastBatchRepository = roastBatchRepository;
        this.brewSessionRepository = brewSessionRepository;
        this.clock = clock;
    }

    @GetMapping("/app/catacion")
    public String index(Authentication authentication,
                        @RequestParam(value = "sessionId", required = false) String rawSessionId,
                        @RequestParam(value = "coffeeLotId", required = false) String rawLotId,
                        @RequestParam(value = "roastBatchId", required = false) String rawBatchId,
                        @RequestParam(value = "viewId", required = false) String rawViewId,
                        Model model) {
        User user = ControllerSupport.currentUser(authentication);

        List<SensoryDescriptor> descriptors = sensoryRepository.findAllDescriptors(user.getId());
        List<OriginalFlavorTaxonomy.WheelSector> familySectors = OriginalFlavorTaxonomy.buildFamilySectors(descriptors);
        List<OriginalFlavorTaxonomy.WheelSector> subfamilySectors = OriginalFlavorTaxonomy.buildSubfamilySectors(descriptors);

        List<CoffeeLot> lots = coffeeLotRepository.findAll(user.getId(), null, false);
        List<RoastBatch> batches = roastBatchRepository.findAllByUser(user.getId(), false);
        List<BrewSession> sessions = brewSessionRepository.findAllByUser(user.getId());
        List<SensoryAssessment> assessments = sensoryRepository.findAllByUser(user.getId());

        Map<String, CoffeeLot> lotMap = new HashMap<>();
        for (CoffeeLot l : lots) lotMap.put(l.getId(), l);
        Map<String, RoastBatch> batchMap = new HashMap<>();
        for (RoastBatch b : batches) batchMap.put(b.getId(), b);
        Map<String, BrewSession> sessionMap = new HashMap<>();
        for (BrewSession s : sessions) sessionMap.put(s.getId(), s);

        String preselectedSessionId = ControllerSupport.trimOrNull(rawSessionId);
        String preselectedLotId = ControllerSupport.trimOrNull(rawLotId);
        String preselectedBatchId = ControllerSupport.trimOrNull(rawBatchId);
        if (preselectedSessionId != null) {
            BrewSession linked = sessionMap.get(preselectedSessionId);
            if (linked != null) {
                if (preselectedLotId == null) preselectedLotId = linked.getCoffeeLotId();
                if (preselectedBatchId == null) preselectedBatchId = linked.getRoastBatchId();
            }
        }

        // Selección de evaluación para gráfico de perfil sensorial (HU-17)
        String viewId = ControllerSupport.trimOrNull(rawViewId);
        SensoryAssessment focusedAssessment = null;
        if (viewId != null) {
            for (SensoryAssessment a : assessments) {
                if (a.getId().equals(viewId)) {
                    focusedAssessment = a;
                    break;
                }
            }
        }
        if (focusedAssessment == null && !assessments.isEmpty()) {
            focusedAssessment = assessments.get(0);
        }

        SensoryRadarChart profileChart = focusedAssessment != null
                ? SensoryRadarChart.build(
                        Collections.singletonList(resolveAssessmentLabel(focusedAssessment, lotMap, sessionMap)),
                        Collections.singletonList(focusedAssessment),
                        Collections.singletonList("#85e4e8"))
                : SensoryRadarChart.build(Collections.emptyList(), Collections.emptyList(), Collections.emptyList());

        model.addAttribute("activeNav", "catacion");
        model.addAttribute("pageTitle", "Catación y Explorador Sensorial — BrewLab");
        model.addAttribute("descriptors", descriptors);
        model.addAttribute("familySectors", familySectors);
        model.addAttribute("subfamilySectors", subfamilySectors);
        model.addAttribute("taxonomyVersion", OriginalFlavorTaxonomy.VERSION);
        model.addAttribute("taxonomyAttribution", OriginalFlavorTaxonomy.ATTRIBUTION);
        model.addAttribute("coffeeLots", lots);
        model.addAttribute("roastBatches", batches);
        model.addAttribute("brewSessions", sessions);
        model.addAttribute("assessments", assessments);
        model.addAttribute("focusedAssessment", focusedAssessment);
        model.addAttribute("profileChart", profileChart);
        model.addAttribute("lotMap", lotMap);
        model.addAttribute("batchMap", batchMap);
        model.addAttribute("sessionMap", sessionMap);
        model.addAttribute("todayIso", LocalDate.now(clock).toString());
        model.addAttribute("preselectedSessionId", preselectedSessionId);
        model.addAttribute("preselectedLotId", preselectedLotId);
        model.addAttribute("preselectedBatchId", preselectedBatchId);
        return "sensory/index";
    }

    @PostMapping("/app/catacion")
    public String handlePost(Authentication authentication,
                             HttpServletRequest req,
                             HttpServletResponse resp) {
        User user = ControllerSupport.currentUser(authentication);
        String action = ControllerSupport.trimOrNull(req.getParameter("action"));

        if ("createAssessment".equals(action)) {
            return handleCreateAssessment(user, req, resp);
        }
        if ("createCustomDescriptor".equals(action)) {
            return handleCreateCustomDescriptor(user, req, resp);
        }
        if ("deleteAssessment".equals(action)) {
            return handleDeleteAssessment(user, req, resp);
        }
        return "redirect:/app/catacion";
    }

    private String handleCreateAssessment(User user, HttpServletRequest req, HttpServletResponse resp) {
        Instant now = Instant.now(clock);
        String evaluatorName = ControllerSupport.trimOrNull(req.getParameter("evaluatorName"));
        if (evaluatorName == null) {
            evaluatorName = user.getDisplayName();
        }
        LocalDate assessedOn;
        try {
            assessedOn = ControllerSupport.parseDateOrNull(req.getParameter("assessedOn"));
        } catch (RuntimeException ex) {
            assessedOn = null;
        }
        if (assessedOn == null) {
            assessedOn = LocalDate.now(clock);
        }

        String brewSessionId = ControllerSupport.trimOrNull(req.getParameter("brewSessionId"));
        String coffeeLotId = ControllerSupport.trimOrNull(req.getParameter("coffeeLotId"));
        String roastBatchId = ControllerSupport.trimOrNull(req.getParameter("roastBatchId"));

        if (brewSessionId != null) {
            BrewSession bs = brewSessionRepository.findById(user.getId(), brewSessionId);
            if (bs != null) {
                if (coffeeLotId == null) coffeeLotId = bs.getCoffeeLotId();
                if (roastBatchId == null) roastBatchId = bs.getRoastBatchId();
            } else {
                brewSessionId = null;
            }
        }
        if (roastBatchId != null && coffeeLotId == null) {
            RoastBatch rb = roastBatchRepository.findById(user.getId(), roastBatchId);
            if (rb != null) {
                coffeeLotId = rb.getCoffeeLotId();
            }
        }

        String attributeScale = ControllerSupport.trimOrNull(req.getParameter("attributeScale"));
        if (attributeScale == null) attributeScale = "1-5";

        Double fragranceAroma = safeDouble(req.getParameter("fragranceAroma"));
        Double flavor = safeDouble(req.getParameter("flavor"));
        Double acidity = safeDouble(req.getParameter("acidity"));
        Double sweetness = safeDouble(req.getParameter("sweetness"));
        Double bitterness = safeDouble(req.getParameter("bitterness"));
        Double bodyTexture = safeDouble(req.getParameter("bodyTexture"));
        Double aftertaste = safeDouble(req.getParameter("aftertaste"));
        Double balance = safeDouble(req.getParameter("balance"));
        String descriptiveNotes = ControllerSupport.trimOrNull(req.getParameter("descriptiveNotes"));

        String assessmentId = Ids.newId();
        String descriptorScale = ControllerSupport.trimOrNull(req.getParameter("descriptorScale"));
        if (descriptorScale == null) descriptorScale = "1-5";

        List<AssessmentDescriptor> selectedDescriptors = new ArrayList<>();
        String[] descriptorIds = req.getParameterValues("descriptorIds");
        if (descriptorIds != null) {
            for (String dId : descriptorIds) {
                String cleanId = ControllerSupport.trimOrNull(dId);
                if (cleanId != null) {
                    Double intensity = safeDouble(req.getParameter("intensity_" + cleanId));
                    String note = ControllerSupport.trimOrNull(req.getParameter("note_" + cleanId));
                    selectedDescriptors.add(new AssessmentDescriptor(
                            Ids.newId(), assessmentId, cleanId, intensity, descriptorScale, note, null
                    ));
                }
            }
        }

        // Bloque afectivo estrictamente separado (PreferenceRecord)
        Double overallLiking = safeDouble(req.getParameter("overallLiking"));
        String likingScale = ControllerSupport.trimOrNull(req.getParameter("likingScale"));
        if (likingScale == null) likingScale = "1-9";
        String wouldRepeat = ControllerSupport.trimOrNull(req.getParameter("wouldRepeat"));
        String affectiveContext = ControllerSupport.trimOrNull(req.getParameter("affectiveContext"));
        String affectiveNotes = ControllerSupport.trimOrNull(req.getParameter("affectiveNotes"));

        PreferenceRecord preferenceRecord = null;
        if (overallLiking != null || wouldRepeat != null || affectiveContext != null || affectiveNotes != null) {
            preferenceRecord = new PreferenceRecord(
                    Ids.newId(), assessmentId, user.getId(), overallLiking, likingScale,
                    wouldRepeat, affectiveContext, affectiveNotes, now
            );
        }

        SensoryAssessment assessment = new SensoryAssessment(
                assessmentId, user.getId(), coffeeLotId, roastBatchId, brewSessionId,
                evaluatorName, assessedOn, attributeScale,
                fragranceAroma, flavor, acidity, sweetness, bitterness,
                bodyTexture, aftertaste, balance, descriptiveNotes, false,
                selectedDescriptors, preferenceRecord, now, now
        );

        sensoryRepository.createAssessment(assessment);
        return ControllerSupport.redirectWithFlash(req, resp, "/app/catacion?viewId=" + assessmentId, "success",
                "Evaluación sensorial descriptiva y bloque afectivo guardados correctamente.");
    }

    private String handleCreateCustomDescriptor(User user, HttpServletRequest req, HttpServletResponse resp) {
        String family = ControllerSupport.trimOrNull(req.getParameter("family"));
        String subfamily = ControllerSupport.trimOrNull(req.getParameter("subfamily"));
        String term = ControllerSupport.trimOrNull(req.getParameter("term"));
        String colorHex = ControllerSupport.trimOrNull(req.getParameter("colorHex"));
        if (colorHex == null || !colorHex.startsWith("#")) {
            colorHex = "#edb17c";
        }
        if (family == null || subfamily == null || term == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/catacion", "error",
                    "Indica familia, subfamilia y término para registrar el descriptor personalizado.");
        }
        SensoryDescriptor custom = new SensoryDescriptor(
                Ids.newId(), user.getId(), family, subfamily, term, colorHex,
                OriginalFlavorTaxonomy.VERSION, true, Instant.now(clock)
        );
        sensoryRepository.createCustomDescriptor(custom);
        return ControllerSupport.redirectWithFlash(req, resp, "/app/catacion#explorador-sabores", "success",
                "Descriptor personalizado «" + term + "» añadido a tu taxonomía sensorial.");
    }

    private String handleDeleteAssessment(User user, HttpServletRequest req, HttpServletResponse resp) {
        String assessmentId = ControllerSupport.trimOrNull(req.getParameter("assessmentId"));
        if (assessmentId != null) {
            sensoryRepository.deleteAssessment(user.getId(), assessmentId);
        }
        return ControllerSupport.redirectWithFlash(req, resp, "/app/catacion", "info",
                "Evaluación sensorial eliminada.");
    }

    private static String resolveAssessmentLabel(SensoryAssessment a,
                                                 Map<String, CoffeeLot> lotMap,
                                                 Map<String, BrewSession> sessionMap) {
        if (a.getBrewSessionId() != null && sessionMap.containsKey(a.getBrewSessionId())) {
            return sessionMap.get(a.getBrewSessionId()).getPlannedRecipeName() + " (" + a.getAssessedOnDisplay() + ")";
        }
        if (a.getCoffeeLotId() != null && lotMap.containsKey(a.getCoffeeLotId())) {
            return lotMap.get(a.getCoffeeLotId()).getName() + " (" + a.getAssessedOnDisplay() + ")";
        }
        return "Catación del " + a.getAssessedOnDisplay();
    }

    private static Double safeDouble(String raw) {
        try {
            return ControllerSupport.parseDoubleOrNull(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
