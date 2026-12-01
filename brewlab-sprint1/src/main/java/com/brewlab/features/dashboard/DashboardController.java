package com.brewlab.features.dashboard;

import com.brewlab.config.DatabaseConfig;
import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.EquipmentRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.data.repositories.UserRepository;
import com.brewlab.data.repositories.WaterProfileRepository;
import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.User;
import com.brewlab.features.ControllerSupport;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/** Controlador Spring MVC del panel principal del Sprint 1 ({@code /app/inicio}). */
@Controller
public class DashboardController {
    private final UserRepository userRepository;
    private final CoffeeLotRepository coffeeLotRepository;
    private final RoastBatchRepository roastBatchRepository;
    private final EquipmentRepository equipmentRepository;
    private final WaterProfileRepository waterProfileRepository;
    private final DatabaseConfig.DatabaseMetadata databaseMetadata;
    private final Clock clock;

    public DashboardController(UserRepository userRepository,
                               CoffeeLotRepository coffeeLotRepository,
                               RoastBatchRepository roastBatchRepository,
                               EquipmentRepository equipmentRepository,
                               WaterProfileRepository waterProfileRepository,
                               DatabaseConfig.DatabaseMetadata databaseMetadata,
                               Clock clock) {
        this.userRepository = userRepository;
        this.coffeeLotRepository = coffeeLotRepository;
        this.roastBatchRepository = roastBatchRepository;
        this.equipmentRepository = equipmentRepository;
        this.waterProfileRepository = waterProfileRepository;
        this.databaseMetadata = databaseMetadata;
        this.clock = clock;
    }

    @GetMapping("/app/inicio")
    public String index(Authentication authentication, Model model) {
        User user = ControllerSupport.currentUser(authentication);
        model.addAttribute("activeNav", "inicio");
        model.addAttribute("pageTitle", "Panel Sprint 1 — BrewLab");
        model.addAttribute("pageHeading", "Panel del Entregable — Sprint 1");
        model.addAttribute("todayFormatted", Formats.date(LocalDate.now(clock)));
        model.addAttribute("dbEngineLabel", databaseMetadata.getEngineLabel());
        model.addAttribute("schemaVersion", Integer.valueOf(databaseMetadata.getSchemaVersion()));

        Map<String, Integer> stats = new HashMap<>();
        stats.put("coffeeLotsCount", Integer.valueOf(
                coffeeLotRepository.findAll(user.getId(), null, false).size()));
        stats.put("roastBatchesCount", Integer.valueOf(
                roastBatchRepository.findAllByUser(user.getId(), false).size()));
        stats.put("equipmentCount", Integer.valueOf(
                equipmentRepository.findAllByUser(user.getId()).size()));
        stats.put("waterProfilesCount", Integer.valueOf(
                waterProfileRepository.findAllByUser(user.getId()).size()));
        model.addAttribute("dashboardStats", stats);

        if (user.isAdmin()) {
            Map<String, Integer> adminSummary = new HashMap<>();
            adminSummary.put("totalUsers", Integer.valueOf(userRepository.countAll()));
            adminSummary.put("activeUsers", Integer.valueOf(userRepository.countActive()));
            adminSummary.put("adminUsers", Integer.valueOf(userRepository.countAdmins()));
            model.addAttribute("adminSummary", adminSummary);
        }
        return "dashboard/index";
    }
}
