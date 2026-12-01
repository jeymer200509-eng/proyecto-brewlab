package com.brewlab.features.auth;

import com.brewlab.data.repositories.UserRepository;
import com.brewlab.domain.Ids;
import com.brewlab.domain.model.Role;
import com.brewlab.domain.model.User;
import com.brewlab.domain.validation.FieldErrors;
import com.brewlab.features.ControllerSupport;
import com.brewlab.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.Instant;
import java.util.regex.Pattern;

/**
 * Controlador Spring MVC de autenticación JWT (HU-01 y HU-02): login, registro y cierre de sesión.
 */
@Controller
public class AuthController {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;

    public AuthController(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService,
                          Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
    }

    @GetMapping("/")
    public String rootRedirect() {
        return "redirect:/app/inicio";
    }

    @GetMapping("/auth/login")
    public String loginForm(Authentication authentication, Model model) {
        if (ControllerSupport.currentUser(authentication) != null) {
            return "redirect:/app/inicio";
        }
        model.addAttribute("pageTitle", "Iniciar sesión — BrewLab Sprint 1");
        return "auth/login";
    }

    @PostMapping("/auth/login")
    public String handleLogin(@RequestParam(value = "email", required = false) String rawEmail,
                              @RequestParam(value = "password", required = false) String password,
                              HttpServletRequest req,
                              HttpServletResponse resp,
                              Model model) {
        String email = ControllerSupport.trimOrNull(rawEmail);
        FieldErrors errors = new FieldErrors();
        if (email == null) {
            errors.add("email", "Introduce tu correo electrónico.");
        }
        if (password == null || password.isEmpty()) {
            errors.add("password", "Introduce tu contraseña.");
        }
        if (!errors.isEmpty()) {
            model.addAttribute("errors", errors.asMap());
            model.addAttribute("formEmail", email);
            return "auth/login";
        }

        User user = userRepository.findByEmail(email);
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            errors.add("general", "Correo o contraseña incorrectos.");
            model.addAttribute("errors", errors.asMap());
            model.addAttribute("formEmail", email);
            return "auth/login";
        }

        if (!user.isActive()) {
            errors.add("general", "Esta cuenta está desactivada. Consulta con el Administrador del prototipo.");
            model.addAttribute("errors", errors.asMap());
            model.addAttribute("formEmail", email);
            return "auth/login";
        }

        Instant now = Instant.now(clock);
        userRepository.updateLastLogin(user.getId(), now);
        String jwt = jwtService.issueToken(user, now);
        ControllerSupport.setJwtCookie(req, resp, jwt, jwtService.getMaxAgeSeconds());
        return ControllerSupport.redirectWithFlash(req, resp, "/app/inicio", "success",
                "Sesión iniciada con JWT (" + user.getRoleLabel() + "). Bienvenido, " + user.getDisplayName() + ".");
    }

    @GetMapping("/auth/registro")
    public String registerForm(Authentication authentication, Model model) {
        if (ControllerSupport.currentUser(authentication) != null) {
            return "redirect:/app/inicio";
        }
        model.addAttribute("pageTitle", "Crear cuenta — BrewLab Sprint 1");
        return "auth/register";
    }

    @PostMapping("/auth/registro")
    public String handleRegister(@RequestParam(value = "displayName", required = false) String rawDisplayName,
                                 @RequestParam(value = "email", required = false) String rawEmail,
                                 @RequestParam(value = "password", required = false) String password,
                                 HttpServletRequest req,
                                 HttpServletResponse resp,
                                 Model model) {
        String displayName = ControllerSupport.trimOrNull(rawDisplayName);
        String email = ControllerSupport.trimOrNull(rawEmail);

        FieldErrors errors = validateRegistration(displayName, email, password, userRepository);
        if (!errors.isEmpty()) {
            model.addAttribute("errors", errors.asMap());
            model.addAttribute("formDisplayName", displayName);
            model.addAttribute("formEmail", email);
            return "auth/register";
        }

        Instant now = Instant.now(clock);
        String passwordHash = passwordEncoder.encode(password);
        User created = userRepository.create(
                Ids.newId(), email, displayName, passwordHash, Role.USUARIO, true, false, now);
        userRepository.updateLastLogin(created.getId(), now);

        String jwt = jwtService.issueToken(created, now);
        ControllerSupport.setJwtCookie(req, resp, jwt, jwtService.getMaxAgeSeconds());
        return ControllerSupport.redirectWithFlash(req, resp, "/app/inicio", "success",
                "Cuenta registrada como Usuario (barista/catador) con sesión JWT activa.");
    }

    @PostMapping("/auth/salir")
    public String handleLogout(Authentication authentication,
                               HttpServletRequest req,
                               HttpServletResponse resp) {
        User current = ControllerSupport.currentUser(authentication);
        if (current != null) {
            userRepository.incrementTokenVersion(current.getId(), Instant.now(clock));
        }
        ControllerSupport.clearJwtCookie(req, resp);
        return ControllerSupport.redirectWithFlash(req, resp, "/auth/login", "info",
                "Sesión cerrada y token JWT invalidado correctamente.");
    }

    public static FieldErrors validateRegistration(String displayName, String email,
                                                   String password, UserRepository userRepo) {
        FieldErrors errors = new FieldErrors();
        if (displayName == null || displayName.length() < 2) {
            errors.add("displayName", "Indica un nombre o alias de al menos 2 caracteres.");
        }
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            errors.add("email", "Introduce un correo electrónico válido.");
        } else if (userRepo != null && userRepo.findByEmail(email) != null) {
            errors.add("email", "Ya existe una cuenta registrada con este correo.");
        }
        if (password == null || password.length() < 8) {
            errors.add("password", "La contraseña debe tener al menos 8 caracteres.");
        }
        return errors;
    }
}
