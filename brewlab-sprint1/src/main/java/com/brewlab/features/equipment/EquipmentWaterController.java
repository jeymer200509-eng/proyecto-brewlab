package com.brewlab.features.equipment;

import com.brewlab.data.repositories.EquipmentRepository;
import com.brewlab.data.repositories.WaterProfileRepository;
import com.brewlab.domain.Ids;
import com.brewlab.domain.model.Equipment;
import com.brewlab.domain.model.User;
import com.brewlab.domain.model.WaterProfile;
import com.brewlab.domain.validation.EquipmentValidators;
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
import java.util.List;
import java.util.Map;

/** Controlador Spring MVC para Equipos y Perfiles de Agua (HU-07). */
@Controller
public class EquipmentWaterController {
    private final EquipmentRepository equipmentRepository;
    private final WaterProfileRepository waterProfileRepository;
    private final Clock clock;

    public EquipmentWaterController(EquipmentRepository equipmentRepository,
                                    WaterProfileRepository waterProfileRepository,
                                    Clock clock) {
        this.equipmentRepository = equipmentRepository;
        this.waterProfileRepository = waterProfileRepository;
        this.clock = clock;
    }

    @GetMapping("/app/equipos")
    public String index(Authentication authentication,
                        @RequestParam(value = "editEquipmentId", required = false) String rawEditEqId,
                        @RequestParam(value = "editWaterId", required = false) String rawEditWaterId,
                        Model model) {
        User user = ControllerSupport.currentUser(authentication);
        populateIndexModel(user,
                ControllerSupport.trimOrNull(rawEditEqId),
                ControllerSupport.trimOrNull(rawEditWaterId),
                model);
        return "equipment/index";
    }

    private void populateIndexModel(User user, String editEqId, String editWaterId, Model model) {
        List<Equipment> equipmentList = equipmentRepository.findAllByUser(user.getId());
        List<WaterProfile> waterProfiles = waterProfileRepository.findAllByUser(user.getId());

        if (editEqId != null && !model.containsAttribute("editEquipment")) {
            model.addAttribute("editEquipment", equipmentRepository.findById(user.getId(), editEqId));
        }
        if (editWaterId != null && !model.containsAttribute("editWater")) {
            model.addAttribute("editWater", waterProfileRepository.findById(user.getId(), editWaterId));
        }

        model.addAttribute("activeNav", "equipos");
        model.addAttribute("pageTitle", "Equipos y Agua — BrewLab Sprint 1");
        model.addAttribute("pageHeading", "Equipos, Métodos y Perfiles de Agua (HU-07)");
        model.addAttribute("equipmentList", equipmentList);
        model.addAttribute("waterProfiles", waterProfiles);
    }

    @PostMapping("/app/equipos")
    public String handlePost(Authentication authentication,
                             HttpServletRequest req,
                             HttpServletResponse resp,
                             Model model) {
        User user = ControllerSupport.currentUser(authentication);
        String action = ControllerSupport.trimOrNull(req.getParameter("action"));
        if ("saveEquipment".equals(action)) {
            return handleSaveEquipment(user, req, resp, model);
        }
        if ("deleteEquipment".equals(action)) {
            String id = ControllerSupport.trimOrNull(req.getParameter("equipmentId"));
            if (id != null) {
                equipmentRepository.delete(user.getId(), id);
            }
            return ControllerSupport.redirectWithFlash(req, resp, "/app/equipos", "info", "Equipo eliminado.");
        }
        if ("saveWater".equals(action)) {
            return handleSaveWater(user, req, resp, model);
        }
        if ("deleteWater".equals(action)) {
            String id = ControllerSupport.trimOrNull(req.getParameter("waterId"));
            if (id != null) {
                waterProfileRepository.delete(user.getId(), id);
            }
            return ControllerSupport.redirectWithFlash(req, resp, "/app/equipos", "info", "Perfil de agua eliminado.");
        }
        return "redirect:/app/equipos";
    }

    private String handleSaveEquipment(User user, HttpServletRequest req, HttpServletResponse resp, Model model) {
        Instant now = Instant.now(clock);
        String id = ControllerSupport.trimOrNull(req.getParameter("equipmentId"));
        Equipment existing = id != null ? equipmentRepository.findById(user.getId(), id) : null;

        Equipment candidate = new Equipment(
                existing != null ? existing.getId() : Ids.newId(),
                user.getId(),
                ControllerSupport.trimOrNull(req.getParameter("type")),
                ControllerSupport.trimOrNull(req.getParameter("brand")),
                ControllerSupport.trimOrNull(req.getParameter("model")),
                ControllerSupport.trimOrNull(req.getParameter("name")),
                ControllerSupport.trimOrNull(req.getParameter("settingsScale")),
                ControllerSupport.trimOrNull(req.getParameter("notes")),
                existing != null && existing.isDemo(),
                existing != null ? existing.getCreatedAt() : now,
                now
        );

        FieldErrors errors = EquipmentValidators.validateEquipment(candidate);
        if (!errors.isEmpty()) {
            model.addAttribute("eqErrors", errors.asMap());
            model.addAttribute("editEquipment", candidate);
            populateIndexModel(user, null, null, model);
            return "equipment/index";
        }

        if (existing == null) {
            equipmentRepository.create(candidate);
            return ControllerSupport.redirectWithFlash(req, resp, "/app/equipos", "success", "Equipo registrado.");
        }
        equipmentRepository.update(candidate);
        return ControllerSupport.redirectWithFlash(req, resp, "/app/equipos", "success", "Equipo actualizado.");
    }

    private String handleSaveWater(User user, HttpServletRequest req, HttpServletResponse resp, Model model) {
        Instant now = Instant.now(clock);
        String id = ControllerSupport.trimOrNull(req.getParameter("waterId"));
        WaterProfile existing = id != null ? waterProfileRepository.findById(user.getId(), id) : null;

        FieldErrors errors = new FieldErrors();
        Double tds = parseDouble(req, "tdsPpm", errors, "TDS inválido.");
        Double gh = parseDouble(req, "hardnessGh", errors, "Dureza inválida.");
        Double kh = parseDouble(req, "alkalinityKh", errors, "Alcalinidad inválida.");
        LocalDate measuredAt = parseDate(req, "measuredAt", errors, "Fecha de medición inválida.");

        WaterProfile candidate = new WaterProfile(
                existing != null ? existing.getId() : Ids.newId(),
                user.getId(),
                ControllerSupport.trimOrNull(req.getParameter("name")),
                ControllerSupport.trimOrNull(req.getParameter("source")),
                tds,
                gh,
                kh,
                ControllerSupport.trimOrNull(req.getParameter("minerals")),
                measuredAt,
                ControllerSupport.trimOrNull(req.getParameter("notes")),
                existing != null && existing.isDemo(),
                existing != null ? existing.getCreatedAt() : now,
                now
        );

        FieldErrors domainErrors = EquipmentValidators.validateWaterProfile(candidate);
        for (Map.Entry<String, String> entry : domainErrors.asMap().entrySet()) {
            errors.add(entry.getKey(), entry.getValue());
        }

        if (!errors.isEmpty()) {
            model.addAttribute("waterErrors", errors.asMap());
            model.addAttribute("editWater", candidate);
            populateIndexModel(user, null, null, model);
            return "equipment/index";
        }

        if (existing == null) {
            waterProfileRepository.create(candidate);
            return ControllerSupport.redirectWithFlash(req, resp, "/app/equipos", "success", "Perfil de agua registrado.");
        }
        waterProfileRepository.update(candidate);
        return ControllerSupport.redirectWithFlash(req, resp, "/app/equipos", "success", "Perfil de agua actualizado.");
    }

    private static Double parseDouble(HttpServletRequest req, String name, FieldErrors errors, String msg) {
        try {
            return ControllerSupport.parseDoubleOrNull(req.getParameter(name));
        } catch (NumberFormatException e) {
            errors.add(name, msg);
            return null;
        }
    }

    private static LocalDate parseDate(HttpServletRequest req, String name, FieldErrors errors, String msg) {
        try {
            return ControllerSupport.parseDateOrNull(req.getParameter(name));
        } catch (RuntimeException e) {
            errors.add(name, msg);
            return null;
        }
    }
}
