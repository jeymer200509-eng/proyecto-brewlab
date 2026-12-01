package com.brewlab.features.admin;

import com.brewlab.config.DatabaseConfig;
import com.brewlab.data.repositories.SystemStatusRepository;
import com.brewlab.data.repositories.UserRepository;
import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.User;
import com.brewlab.domain.sensory.OriginalFlavorTaxonomy;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

/**
 * Controlador Spring MVC exclusivo del perfil Administrador ({@code /app/admin/estado}, HU-20):
 * muestra el estado funcional general del prototipo, conectividad con PostgreSQL 15 externo,
 * verificación de las 15 tablas, conteos agregados y cuentas de prueba para cierre de entrega.
 */
@Controller
public class AdminSystemStatusController {

    private final SystemStatusRepository systemStatusRepository;
    private final UserRepository userRepository;
    private final DatabaseConfig.DatabaseMetadata databaseMetadata;
    private final Clock clock;
    private final ZoneId zone;

    public AdminSystemStatusController(SystemStatusRepository systemStatusRepository,
                                       UserRepository userRepository,
                                       DatabaseConfig.DatabaseMetadata databaseMetadata,
                                       Clock clock,
                                       ZoneId zone) {
        this.systemStatusRepository = systemStatusRepository;
        this.userRepository = userRepository;
        this.databaseMetadata = databaseMetadata;
        this.clock = clock;
        this.zone = zone;
    }

    @GetMapping("/app/admin/estado")
    public String status(Authentication authentication, Model model) {
        boolean dbReachable = systemStatusRepository.isDatabaseReachable();
        Map<String, SystemStatusRepository.TableHealth> tables = systemStatusRepository.inspectAllTables();
        long healthyTables = tables.values().stream().filter(SystemStatusRepository.TableHealth::isAccessible).count();
        List<User> allUsers = userRepository.findAll();
        long demoUsersCount = allUsers.stream().filter(User::isDemo).count();

        model.addAttribute("activeNav", "admin-estado");
        model.addAttribute("pageTitle", "Estado Funcional del Sistema — BrewLab v1.0.0");
        model.addAttribute("dbReachable", Boolean.valueOf(dbReachable));
        model.addAttribute("dbEngineLabel", databaseMetadata.getEngineLabel());
        model.addAttribute("schemaLabel", databaseMetadata.getSchemaLabel());
        model.addAttribute("tables", tables.values());
        model.addAttribute("healthyTablesCount", Long.valueOf(healthyTables));
        model.addAttribute("expectedTablesCount", Integer.valueOf(tables.size()));
        model.addAttribute("totalUsers", Integer.valueOf(userRepository.countAll()));
        model.addAttribute("activeUsers", Integer.valueOf(userRepository.countActive()));
        model.addAttribute("adminUsers", Integer.valueOf(userRepository.countAdmins()));
        model.addAttribute("demoUsersCount", Long.valueOf(demoUsersCount));
        model.addAttribute("users", allUsers);
        model.addAttribute("taxonomyVersion", OriginalFlavorTaxonomy.VERSION);
        model.addAttribute("checkedAt", Formats.dateTime(Instant.now(clock), zone));
        model.addAttribute("javaVersion", System.getProperty("java.version"));
        return "admin/status";
    }
}
