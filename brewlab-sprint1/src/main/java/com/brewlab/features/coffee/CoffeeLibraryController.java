package com.brewlab.features.coffee;

import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.domain.Ids;
import com.brewlab.domain.calc.RoastAge;
import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.CoffeeLot;
import com.brewlab.domain.model.RoastBatch;
import com.brewlab.domain.model.User;
import com.brewlab.domain.validation.CoffeeValidators;
import com.brewlab.domain.validation.FieldErrors;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador Spring MVC para Biblioteca de Cafés (HU-05, HU-06) y días desde tostión (HU-08).
 */
@Controller
public class CoffeeLibraryController {

    public static final class BatchView {
        private final RoastBatch batch;
        private final RoastAge age;

        public BatchView(RoastBatch batch, RoastAge age) {
            this.batch = batch;
            this.age = age;
        }

        public RoastBatch getBatch() {
            return batch;
        }

        public RoastAge getAge() {
            return age;
        }
    }

    private final CoffeeLotRepository coffeeLotRepository;
    private final RoastBatchRepository roastBatchRepository;
    private final Clock clock;

    public CoffeeLibraryController(CoffeeLotRepository coffeeLotRepository,
                                   RoastBatchRepository roastBatchRepository,
                                   Clock clock) {
        this.coffeeLotRepository = coffeeLotRepository;
        this.roastBatchRepository = roastBatchRepository;
        this.clock = clock;
    }

    @GetMapping("/app/cafes")
    public String listLots(Authentication authentication,
                           @RequestParam(value = "q", required = false) String rawQuery,
                           @RequestParam(value = "archived", required = false) String archived,
                           @RequestParam(value = "editId", required = false) String rawEditId,
                           Model model) {
        User user = ControllerSupport.currentUser(authentication);
        String q = ControllerSupport.trimOrNull(rawQuery);
        boolean showArchived = "true".equalsIgnoreCase(archived);

        populateLotListModel(user, q, showArchived, ControllerSupport.trimOrNull(rawEditId), model);
        return "coffee/list";
    }

    private void populateLotListModel(User user, String q, boolean showArchived, String editId, Model model) {
        List<CoffeeLot> lots = coffeeLotRepository.findAll(user.getId(), q, showArchived);
        Map<String, List<BatchView>> batchesByLot = new HashMap<>();
        LocalDate today = LocalDate.now(clock);
        for (CoffeeLot lot : lots) {
            List<RoastBatch> rawBatches = roastBatchRepository.findByCoffeeLot(user.getId(), lot.getId(), showArchived);
            List<BatchView> views = new ArrayList<>(rawBatches.size());
            for (RoastBatch b : rawBatches) {
                views.add(new BatchView(b, b.ageAt(today)));
            }
            batchesByLot.put(lot.getId(), views);
        }
        if (editId != null && !model.containsAttribute("editLot")) {
            model.addAttribute("editLot", coffeeLotRepository.findById(user.getId(), editId));
        }
        model.addAttribute("activeNav", "cafes");
        model.addAttribute("pageTitle", "Biblioteca de Cafés — BrewLab Sprint 1");
        model.addAttribute("pageHeading", "Biblioteca de Cafés (HU-05, HU-06 y HU-08)");
        model.addAttribute("lots", lots);
        model.addAttribute("batchesByLot", batchesByLot);
        model.addAttribute("query", q);
        model.addAttribute("showArchived", Boolean.valueOf(showArchived));
        model.addAttribute("todayFormatted", Formats.date(today));
    }

    @GetMapping("/app/cafes/lote")
    public String lotDetail(Authentication authentication,
                            @RequestParam(value = "id", required = false) String rawId,
                            @RequestParam(value = "coffeeLotId", required = false) String rawLotId,
                            @RequestParam(value = "archived", required = false) String archived,
                            @RequestParam(value = "editBatchId", required = false) String rawEditBatchId,
                            HttpServletRequest req,
                            HttpServletResponse resp,
                            Model model) {
        User user = ControllerSupport.currentUser(authentication);
        String lotId = ControllerSupport.trimOrNull(rawId);
        if (lotId == null) {
            lotId = ControllerSupport.trimOrNull(rawLotId);
        }
        CoffeeLot lot = coffeeLotRepository.findById(user.getId(), lotId);
        if (lot == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/cafes", "error",
                    "Lote de café no encontrado o sin acceso.");
        }
        boolean showArchived = "true".equalsIgnoreCase(archived);
        populateLotDetailModel(user, lot, showArchived, ControllerSupport.trimOrNull(rawEditBatchId), model);
        return "coffee/detail";
    }

    private void populateLotDetailModel(User user, CoffeeLot lot, boolean showArchived,
                                        String editBatchId, Model model) {
        LocalDate today = LocalDate.now(clock);
        List<RoastBatch> rawBatches = roastBatchRepository.findByCoffeeLot(user.getId(), lot.getId(), showArchived);
        List<BatchView> batchViews = new ArrayList<>(rawBatches.size());
        for (RoastBatch b : rawBatches) {
            batchViews.add(new BatchView(b, b.ageAt(today)));
        }
        if (editBatchId != null && !model.containsAttribute("editBatch")) {
            RoastBatch editBatch = roastBatchRepository.findById(user.getId(), editBatchId);
            if (editBatch != null && lot.getId().equals(editBatch.getCoffeeLotId())) {
                model.addAttribute("editBatch", editBatch);
            }
        }
        model.addAttribute("activeNav", "cafes");
        model.addAttribute("pageTitle", lot.getName() + " — Ficha de Café");
        model.addAttribute("pageHeading", lot.getCode() + " — " + lot.getName());
        model.addAttribute("lot", lot);
        model.addAttribute("batchViews", batchViews);
        model.addAttribute("showArchived", Boolean.valueOf(showArchived));
        model.addAttribute("todayIso", today.toString());
        model.addAttribute("todayFormatted", Formats.date(today));
    }

    @PostMapping("/app/cafes")
    public String handlePost(Authentication authentication,
                             HttpServletRequest req,
                             HttpServletResponse resp,
                             Model model) {
        String action = ControllerSupport.trimOrNull(req.getParameter("action"));
        User user = ControllerSupport.currentUser(authentication);
        if ("saveLot".equals(action)) {
            return handleSaveLot(user, req, resp, model);
        }
        if ("archiveLot".equals(action) || "unarchiveLot".equals(action)) {
            return handleToggleArchiveLot(user, req, resp, "archiveLot".equals(action));
        }
        if ("saveBatch".equals(action)) {
            return handleSaveBatch(user, req, resp, model);
        }
        if ("archiveBatch".equals(action) || "unarchiveBatch".equals(action)) {
            return handleToggleArchiveBatch(user, req, resp, "archiveBatch".equals(action));
        }
        return "redirect:/app/cafes";
    }

    private String handleSaveLot(User user, HttpServletRequest req, HttpServletResponse resp, Model model) {
        Instant now = Instant.now(clock);
        String id = ControllerSupport.trimOrNull(req.getParameter("id"));
        CoffeeLot existing = id != null ? coffeeLotRepository.findById(user.getId(), id) : null;

        FieldErrors parseErrors = new FieldErrors();
        Integer altMin = parseIntField(req, "altitudeMin", parseErrors, "Altitud mínima inválida.");
        Integer altMax = parseIntField(req, "altitudeMax", parseErrors, "Altitud máxima inválida.");
        LocalDate receivedOn = parseDateField(req, "receivedOn", parseErrors, "Fecha de recepción inválida.");
        Double moisture = parseDoubleField(req, "moisturePct", parseErrors, "Humedad inválida.");
        Double density = parseDoubleField(req, "density", parseErrors, "Densidad inválida.");

        CoffeeLot candidate = new CoffeeLot(
                existing != null ? existing.getId() : Ids.newId(),
                user.getId(),
                ControllerSupport.trimOrNull(req.getParameter("code")),
                ControllerSupport.trimOrNull(req.getParameter("name")),
                ControllerSupport.trimOrNull(req.getParameter("country")),
                ControllerSupport.trimOrNull(req.getParameter("region")),
                ControllerSupport.trimOrNull(req.getParameter("municipality")),
                ControllerSupport.trimOrNull(req.getParameter("farm")),
                ControllerSupport.trimOrNull(req.getParameter("producer")),
                ControllerSupport.trimOrNull(req.getParameter("species")),
                ControllerSupport.trimOrNull(req.getParameter("variety")),
                ControllerSupport.trimOrNull(req.getParameter("process")),
                altMin,
                altMax,
                ControllerSupport.trimOrNull(req.getParameter("harvest")),
                receivedOn,
                moisture,
                density,
                ControllerSupport.trimOrNull(req.getParameter("screenSize")),
                ControllerSupport.trimOrNull(req.getParameter("notes")),
                existing != null && existing.isDemo(),
                existing != null ? existing.getArchivedAt() : null,
                existing != null ? existing.getCreatedAt() : now,
                now
        );

        FieldErrors domainErrors = CoffeeValidators.validateCoffeeLot(candidate);
        for (Map.Entry<String, String> entry : domainErrors.asMap().entrySet()) {
            parseErrors.add(entry.getKey(), entry.getValue());
        }

        if (!parseErrors.isEmpty()) {
            model.addAttribute("lotErrors", parseErrors.asMap());
            model.addAttribute("editLot", candidate);
            populateLotListModel(user, null, false, null, model);
            return "coffee/list";
        }

        if (existing == null) {
            coffeeLotRepository.create(candidate);
            return ControllerSupport.redirectWithFlash(req, resp, "/app/cafes/lote?id=" + candidate.getId(),
                    "success", "Lote de café registrado. Ahora puedes asociarle fechas de tostión.");
        }
        coffeeLotRepository.update(candidate);
        return ControllerSupport.redirectWithFlash(req, resp, "/app/cafes/lote?id=" + candidate.getId(),
                "success", "Ficha del lote de café actualizada.");
    }

    private String handleToggleArchiveLot(User user, HttpServletRequest req, HttpServletResponse resp, boolean archive) {
        String id = ControllerSupport.trimOrNull(req.getParameter("id"));
        CoffeeLot existing = coffeeLotRepository.findById(user.getId(), id);
        if (existing == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/cafes", "error", "Lote no encontrado.");
        }
        Instant now = Instant.now(clock);
        CoffeeLot updated = new CoffeeLot(
                existing.getId(), existing.getUserId(), existing.getCode(), existing.getName(),
                existing.getCountry(), existing.getRegion(), existing.getMunicipality(),
                existing.getFarm(), existing.getProducer(), existing.getSpecies(), existing.getVariety(),
                existing.getProcess(), existing.getAltitudeMin(), existing.getAltitudeMax(),
                existing.getHarvest(), existing.getReceivedOn(), existing.getMoisturePct(),
                existing.getDensity(), existing.getScreenSize(), existing.getNotes(),
                existing.isDemo(), archive ? now : null, existing.getCreatedAt(), now
        );
        coffeeLotRepository.update(updated);
        return ControllerSupport.redirectWithFlash(req, resp, "/app/cafes?archived=true", "info",
                archive ? "Lote de café archivado." : "Lote de café restaurado.");
    }

    private String handleSaveBatch(User user, HttpServletRequest req, HttpServletResponse resp, Model model) {
        String coffeeLotId = ControllerSupport.trimOrNull(req.getParameter("coffeeLotId"));
        CoffeeLot lot = coffeeLotRepository.findById(user.getId(), coffeeLotId);
        if (lot == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/cafes", "error",
                    "Lote de café no encontrado.");
        }

        Instant now = Instant.now(clock);
        String batchId = ControllerSupport.trimOrNull(req.getParameter("batchId"));
        RoastBatch existing = batchId != null ? roastBatchRepository.findById(user.getId(), batchId) : null;

        FieldErrors parseErrors = new FieldErrors();
        LocalDate roastDate = parseDateField(req, "roastDate", parseErrors, "Fecha de tostión inválida (usa AAAA-MM-DD).");
        Double weightLoss = parseDoubleField(req, "weightLossPct", parseErrors, "Pérdida de masa inválida.");
        Double agtron = parseDoubleField(req, "agtron", parseErrors, "Valor Agtron inválido.");
        LocalDate openedOn = parseDateField(req, "openedOn", parseErrors, "Fecha de apertura inválida.");
        LocalDate preferredBy = parseDateField(req, "preferredByDate", parseErrors, "Fecha preferente inválida.");
        Double availWeight = parseDoubleField(req, "availableWeightG", parseErrors, "Peso disponible inválido.");

        RoastBatch candidate = new RoastBatch(
                existing != null ? existing.getId() : Ids.newId(),
                user.getId(),
                lot.getId(),
                ControllerSupport.trimOrNull(req.getParameter("batchCode")),
                roastDate,
                ControllerSupport.trimOrNull(req.getParameter("roastLevel")),
                ControllerSupport.trimOrNull(req.getParameter("roaster")),
                ControllerSupport.trimOrNull(req.getParameter("machine")),
                ControllerSupport.trimOrNull(req.getParameter("roastNotes")),
                weightLoss,
                agtron,
                openedOn,
                preferredBy,
                availWeight,
                existing != null && existing.isDemo(),
                existing != null ? existing.getArchivedAt() : null,
                existing != null ? existing.getCreatedAt() : now,
                now
        );

        FieldErrors domainErrors = CoffeeValidators.validateRoastBatch(candidate);
        for (Map.Entry<String, String> entry : domainErrors.asMap().entrySet()) {
            parseErrors.add(entry.getKey(), entry.getValue());
        }

        if (!parseErrors.isEmpty()) {
            model.addAttribute("batchErrors", parseErrors.asMap());
            model.addAttribute("editBatch", candidate);
            populateLotDetailModel(user, lot, false, null, model);
            return "coffee/detail";
        }

        if (existing == null) {
            roastBatchRepository.create(candidate);
        } else {
            roastBatchRepository.update(candidate);
        }

        LocalDate today = LocalDate.now(clock);
        RoastAge age = candidate.ageAt(today);
        if (age.isFuture()) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/cafes/lote?id=" + lot.getId(), "warn",
                    "Lote de tostión guardado con ADVERTENCIA: la fecha de tostión (" + candidate.getRoastDate()
                            + ") es futura respecto a hoy (" + today + ").");
        }
        return ControllerSupport.redirectWithFlash(req, resp, "/app/cafes/lote?id=" + lot.getId(), "success",
                "Lote de tostión " + candidate.getBatchCode() + " guardado (" + age.getDays() + " días desde tostión).");
    }

    private String handleToggleArchiveBatch(User user, HttpServletRequest req, HttpServletResponse resp, boolean archive) {
        String batchId = ControllerSupport.trimOrNull(req.getParameter("batchId"));
        RoastBatch existing = roastBatchRepository.findById(user.getId(), batchId);
        if (existing == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/cafes", "error", "Lote de tostión no encontrado.");
        }
        Instant now = Instant.now(clock);
        RoastBatch updated = new RoastBatch(
                existing.getId(), existing.getUserId(), existing.getCoffeeLotId(),
                existing.getBatchCode(), existing.getRoastDate(), existing.getRoastLevel(),
                existing.getRoaster(), existing.getMachine(), existing.getRoastNotes(),
                existing.getWeightLossPct(), existing.getAgtron(), existing.getOpenedOn(),
                existing.getPreferredByDate(), existing.getAvailableWeightG(),
                existing.isDemo(), archive ? now : null, existing.getCreatedAt(), now
        );
        roastBatchRepository.update(updated);
        return ControllerSupport.redirectWithFlash(req, resp,
                "/app/cafes/lote?id=" + existing.getCoffeeLotId() + "&archived=true", "info",
                archive ? "Lote de tostión archivado." : "Lote de tostión restaurado.");
    }

    private static Integer parseIntField(HttpServletRequest req, String name, FieldErrors errors, String msg) {
        try {
            return ControllerSupport.parseIntOrNull(req.getParameter(name));
        } catch (NumberFormatException e) {
            errors.add(name, msg);
            return null;
        }
    }

    private static Double parseDoubleField(HttpServletRequest req, String name, FieldErrors errors, String msg) {
        try {
            return ControllerSupport.parseDoubleOrNull(req.getParameter(name));
        } catch (NumberFormatException e) {
            errors.add(name, msg);
            return null;
        }
    }

    private static LocalDate parseDateField(HttpServletRequest req, String name, FieldErrors errors, String msg) {
        try {
            return ControllerSupport.parseDateOrNull(req.getParameter(name));
        } catch (RuntimeException e) {
            errors.add(name, msg);
            return null;
        }
    }
}
