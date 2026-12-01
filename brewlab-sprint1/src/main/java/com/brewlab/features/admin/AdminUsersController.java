package com.brewlab.features.admin;

import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.EquipmentRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.data.repositories.UserRepository;
import com.brewlab.data.repositories.WaterProfileRepository;
import com.brewlab.domain.Ids;
import com.brewlab.domain.model.Role;
import com.brewlab.domain.model.User;
import com.brewlab.domain.validation.FieldErrors;
import com.brewlab.features.ControllerSupport;
import com.brewlab.features.auth.AuthController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador Spring MVC exclusivo del perfil Administrador ({@code /app/admin/usuarios}).
 * Protegido en Spring Security con {@code hasRole("ADMIN")} (HU-03 y HU-04).
 */
@Controller
public class AdminUsersController {
    private final UserRepository userRepository;
    private final CoffeeLotRepository coffeeLotRepository;
    private final RoastBatchRepository roastBatchRepository;
    private final EquipmentRepository equipmentRepository;
    private final WaterProfileRepository waterProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AdminUsersController(UserRepository userRepository,
                                CoffeeLotRepository coffeeLotRepository,
                                RoastBatchRepository roastBatchRepository,
                                EquipmentRepository equipmentRepository,
                                WaterProfileRepository waterProfileRepository,
                                PasswordEncoder passwordEncoder,
                                Clock clock) {
        this.userRepository = userRepository;
        this.coffeeLotRepository = coffeeLotRepository;
        this.roastBatchRepository = roastBatchRepository;
        this.equipmentRepository = equipmentRepository;
        this.waterProfileRepository = waterProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @GetMapping("/app/admin/usuarios")
    public String listUsers(Model model) {
        populateAdminModel(model);
        return "admin/users";
    }

    @PostMapping("/app/admin/usuarios")
    public String handlePost(Authentication authentication,
                             HttpServletRequest req,
                             HttpServletResponse resp,
                             Model model) {
        User current = ControllerSupport.currentUser(authentication);
        String action = ControllerSupport.trimOrNull(req.getParameter("action"));
        if ("createUser".equals(action)) {
            return handleCreateUser(req, resp, model);
        }
        if ("toggleActive".equals(action)) {
            return handleToggleActive(req, resp, current);
        }
        if ("changeRole".equals(action)) {
            return handleChangeRole(req, resp, current);
        }
        return "redirect:/app/admin/usuarios";
    }

    private void populateAdminModel(Model model) {
        List<User> users = userRepository.findAll();

        Map<String, Integer> systemSummary = new HashMap<>();
        systemSummary.put("totalUsers", Integer.valueOf(users.size()));
        systemSummary.put("activeUsers", Integer.valueOf(userRepository.countActive()));
        systemSummary.put("totalCoffeeLots", Integer.valueOf(coffeeLotRepository.countAllGlobal()));
        systemSummary.put("totalRoastBatches", Integer.valueOf(roastBatchRepository.countAllGlobal()));
        systemSummary.put("totalEquipment", Integer.valueOf(equipmentRepository.countAllGlobal()));
        systemSummary.put("totalWaterProfiles", Integer.valueOf(waterProfileRepository.countAllGlobal()));

        model.addAttribute("activeNav", "admin-usuarios");
        model.addAttribute("pageTitle", "Gestión de Cuentas y Perfiles — BrewLab Sprint 1");
        model.addAttribute("pageHeading", "Gestión de Cuentas y Perfiles (HU-03 y HU-04)");
        model.addAttribute("usersList", users);
        model.addAttribute("systemSummary", systemSummary);
    }

    private String handleCreateUser(HttpServletRequest req, HttpServletResponse resp, Model model) {
        String displayName = ControllerSupport.trimOrNull(req.getParameter("displayName"));
        String email = ControllerSupport.trimOrNull(req.getParameter("email"));
        String password = req.getParameter("password");
        Role role = Role.fromCode(req.getParameter("role"));
        boolean isDemo = "on".equalsIgnoreCase(req.getParameter("isDemo"))
                || "true".equalsIgnoreCase(req.getParameter("isDemo"));

        FieldErrors errors = AuthController.validateRegistration(displayName, email, password, userRepository);
        if (role == null) {
            errors.add("role", "Selecciona un perfil válido (USUARIO o ADMIN).");
        }
        if (!errors.isEmpty()) {
            model.addAttribute("createErrors", errors.asMap());
            model.addAttribute("formDisplayName", displayName);
            model.addAttribute("formEmail", email);
            model.addAttribute("formRole", req.getParameter("role"));
            populateAdminModel(model);
            return "admin/users";
        }

        Instant now = Instant.now(clock);
        String passwordHash = passwordEncoder.encode(password);
        User created = userRepository.create(
                Ids.newId(), email, displayName, passwordHash, role, true, isDemo, now);

        return ControllerSupport.redirectWithFlash(req, resp, "/app/admin/usuarios", "success",
                "Cuenta creada para " + created.getEmail() + " con perfil " + created.getRoleLabel() + ".");
    }

    private String handleToggleActive(HttpServletRequest req, HttpServletResponse resp, User current) {
        String targetUserId = ControllerSupport.trimOrNull(req.getParameter("userId"));
        boolean targetActive = "true".equalsIgnoreCase(req.getParameter("active"));

        if (targetUserId == null || !Ids.isValid(targetUserId)) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/admin/usuarios", "error", "Usuario inválido.");
        }
        if (current != null && current.getId().equals(targetUserId) && !targetActive) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/admin/usuarios", "warn",
                    "No puedes desactivar tu propia cuenta administradora mientras estás en sesión.");
        }
        User target = userRepository.findById(targetUserId);
        if (target == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/admin/usuarios", "error", "Cuenta no encontrada.");
        }

        userRepository.setActive(targetUserId, targetActive, Instant.now(clock));
        return ControllerSupport.redirectWithFlash(req, resp, "/app/admin/usuarios", "info",
                targetActive
                        ? "Cuenta activada: " + target.getEmail() + "."
                        : "Cuenta desactivada y sesiones JWT revocadas: " + target.getEmail() + ".");
    }

    private String handleChangeRole(HttpServletRequest req, HttpServletResponse resp, User current) {
        String targetUserId = ControllerSupport.trimOrNull(req.getParameter("userId"));
        Role targetRole = Role.fromCode(req.getParameter("role"));

        if (targetUserId == null || !Ids.isValid(targetUserId) || targetRole == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/admin/usuarios", "error", "Parámetros inválidos.");
        }
        if (current != null && current.getId().equals(targetUserId) && targetRole != Role.ADMIN) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/admin/usuarios", "warn",
                    "No puedes retirar tu propio perfil Administrador en sesión.");
        }
        User target = userRepository.findById(targetUserId);
        if (target == null) {
            return ControllerSupport.redirectWithFlash(req, resp, "/app/admin/usuarios", "error", "Cuenta no encontrada.");
        }

        userRepository.updateRole(targetUserId, targetRole, Instant.now(clock));
        return ControllerSupport.redirectWithFlash(req, resp, "/app/admin/usuarios", "success",
                "Perfil de " + target.getEmail() + " actualizado a " + targetRole.getLabel() + ".");
    }
}
