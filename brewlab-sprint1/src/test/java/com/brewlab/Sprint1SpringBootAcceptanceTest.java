package com.brewlab;

import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.EquipmentRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.data.repositories.UserRepository;
import com.brewlab.data.repositories.WaterProfileRepository;
import com.brewlab.data.seed.Sprint1DemoSeeder;
import com.brewlab.domain.calc.RoastAge;
import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.CoffeeLot;
import com.brewlab.domain.model.Equipment;
import com.brewlab.domain.model.RoastBatch;
import com.brewlab.domain.model.Role;
import com.brewlab.domain.model.User;
import com.brewlab.domain.model.WaterProfile;
import com.brewlab.security.JwtService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integración Spring Boot + Spring MVC + Spring Security + Thymeleaf
 * cubriendo las 8 historias del Sprint 1 (HU-01 a HU-08).
 */
@SpringBootTest(properties = {
        "brewlab.db.in-memory=true",
        "brewlab.seed-demo-on-startup=true"
})
@AutoConfigureMockMvc
class Sprint1SpringBootAcceptanceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CoffeeLotRepository coffeeLotRepository;

    @Autowired
    private RoastBatchRepository roastBatchRepository;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private WaterProfileRepository waterProfileRepository;

    @Autowired
    private Clock clock;

    /**
     * Simula double-submit CSRF contra {@code CookieCsrfTokenRepository} sin reemplazar
     * el repositorio del {@code CsrfFilter} como hace {@code SecurityMockMvcRequestPostProcessors.csrf()}.
     */
    private static RequestPostProcessor csrf() {
        return request -> {
            String token = "brewlab-test-xsrf-token";
            boolean hasXsrf = false;
            Cookie[] current = request.getCookies();
            if (current != null) {
                for (Cookie c : current) {
                    if ("XSRF-TOKEN".equals(c.getName())) {
                        token = c.getValue();
                        hasXsrf = true;
                        break;
                    }
                }
            }
            if (!hasXsrf) {
                Cookie xsrf = new Cookie("XSRF-TOKEN", token);
                if (current == null || current.length == 0) {
                    request.setCookies(xsrf);
                } else {
                    Cookie[] next = Arrays.copyOf(current, current.length + 1);
                    next[current.length] = xsrf;
                    request.setCookies(next);
                }
            }
            request.setParameter("_csrf", token);
            return request;
        };
    }

    private Cookie loginAndGetJwtCookie(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .with(csrf())
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/app/inicio"))
                .andReturn();
        Cookie jwtCookie = result.getResponse().getCookie(JwtService.COOKIE_NAME);
        assertNotNull(jwtCookie, "Debe emitirse la cookie JWT HttpOnly");
        assertTrue(jwtCookie.isHttpOnly(), "La cookie JWT debe ser HttpOnly");
        return jwtCookie;
    }

    @Test
    void hu01_hu02_login_cookie_httponly_csrf_and_logout_revocation() throws Exception {
        // Login page contiene campo oculto _csrf para formularios Thymeleaf
        mockMvc.perform(get("/auth/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")));

        // Petición sin cookie JWT a ruta protegida redirige al login
        mockMvc.perform(get("/app/inicio"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));

        // HU-01: Inicio de sesión válido emite JWT en cookie HttpOnly
        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint1DemoSeeder.DEMO_BARISTA_EMAIL, Sprint1DemoSeeder.DEMO_BARISTA_PASS);

        mockMvc.perform(get("/app/inicio").cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cada café,")))
                .andExpect(content().string(containsString("scientific-immersion.css")))
                .andExpect(content().string(not(containsString("/app/admin/usuarios"))));

        // El token CSRF emitido en GET no debe rotarse ni eliminarse en GET autenticados posteriores
        MvcResult homeGet = mockMvc.perform(get("/app/inicio").cookie(baristaJwt))
                .andExpect(status().isOk())
                .andReturn();
        Cookie xsrfCookie = homeGet.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(xsrfCookie, "Debe emitirse cookie XSRF-TOKEN en GET autenticado");
        assertFalse(xsrfCookie.getValue().isBlank(), "XSRF-TOKEN no debe venir vacío");

        MvcResult equipsGet = mockMvc.perform(get("/app/equipos").cookie(baristaJwt, xsrfCookie))
                .andExpect(status().isOk())
                .andReturn();
        Cookie rotatedOnEquips = equipsGet.getResponse().getCookie("XSRF-TOKEN");
        assertTrue(rotatedOnEquips == null || xsrfCookie.getValue().equals(rotatedOnEquips.getValue()),
                "GET /app/equipos autenticado no debe rotar XSRF-TOKEN");

        MvcResult faviconGet = mockMvc.perform(get("/favicon.ico").cookie(baristaJwt, xsrfCookie))
                .andReturn();
        Cookie rotatedOnFavicon = faviconGet.getResponse().getCookie("XSRF-TOKEN");
        assertTrue(rotatedOnFavicon == null || xsrfCookie.getValue().equals(rotatedOnFavicon.getValue()),
                "GET /favicon.ico autenticado no debe invalidar ni rotar XSRF-TOKEN");

        // Petición POST sin CSRF o con token inválido es rechazada (403 Forbidden)
        mockMvc.perform(post("/auth/salir").cookie(baristaJwt, xsrfCookie))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/auth/salir")
                        .cookie(baristaJwt, xsrfCookie)
                        .param("_csrf", "token-invalido"))
                .andExpect(status().isForbidden());

        // HU-02: Cierre de sesión con cookie XSRF-TOKEN y parámetro _csrf coincidente
        User beforeLogout = userRepository.findByEmail(Sprint1DemoSeeder.DEMO_BARISTA_EMAIL);
        MvcResult logoutResult = mockMvc.perform(post("/auth/salir")
                        .cookie(baristaJwt, xsrfCookie)
                        .param("_csrf", xsrfCookie.getValue()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"))
                .andReturn();
        Cookie cleared = logoutResult.getResponse().getCookie(JwtService.COOKIE_NAME);
        assertNotNull(cleared);
        assertEquals(0, cleared.getMaxAge());

        User afterLogout = userRepository.findByEmail(Sprint1DemoSeeder.DEMO_BARISTA_EMAIL);
        assertEquals(beforeLogout.getTokenVersion() + 1, afterLogout.getTokenVersion());

        // Reutilizar el JWT anterior debe ser rechazado por Spring Security
        mockMvc.perform(get("/app/inicio").cookie(baristaJwt))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));
    }

    @Test
    void hu03_hu04_roles_admin_user_management_and_server_authorization() throws Exception {
        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint1DemoSeeder.DEMO_BARISTA_EMAIL, Sprint1DemoSeeder.DEMO_BARISTA_PASS);
        Cookie adminJwt = loginAndGetJwtCookie(
                Sprint1DemoSeeder.DEMO_ADMIN_EMAIL, Sprint1DemoSeeder.DEMO_ADMIN_PASS);

        // HU-04: Un usuario estándar recibe 403 Forbidden si intenta acceder a /app/admin/usuarios
        mockMvc.perform(get("/app/admin/usuarios").cookie(baristaJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/app/admin/usuarios")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "createUser")
                        .param("displayName", "Intruso")
                        .param("email", "intruso@brewlab.co")
                        .param("password", "Clave12345")
                        .param("role", "ADMIN"))
                .andExpect(status().isForbidden());

        // HU-03: El Administrador accede al panel y crea una cuenta de prueba
        mockMvc.perform(get("/app/admin/usuarios").cookie(adminJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cuentas registradas y control de perfiles")));

        mockMvc.perform(post("/app/admin/usuarios")
                        .with(csrf())
                        .cookie(adminJwt)
                        .param("action", "createUser")
                        .param("displayName", "Catador Sprint 1")
                        .param("email", "catador.s1@brewlab.co")
                        .param("password", "Catador2026!")
                        .param("role", "USUARIO")
                        .param("isDemo", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/app/admin/usuarios"));

        User created = userRepository.findByEmail("catador.s1@brewlab.co");
        assertNotNull(created);
        assertEquals(Role.USUARIO, created.getRole());
        assertTrue(created.isActive());

        // La nueva cuenta puede iniciar sesión
        Cookie createdJwt = loginAndGetJwtCookie("catador.s1@brewlab.co", "Catador2026!");
        mockMvc.perform(get("/app/inicio").cookie(createdJwt))
                .andExpect(status().isOk());

        // El Administrador desactiva la cuenta: revoca inmediatamente su JWT y bloquea nuevo login
        mockMvc.perform(post("/app/admin/usuarios")
                        .with(csrf())
                        .cookie(adminJwt)
                        .param("action", "toggleActive")
                        .param("userId", created.getId())
                        .param("active", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/app/admin/usuarios"));

        User disabled = userRepository.findById(created.getId());
        assertFalse(disabled.isActive());

        mockMvc.perform(get("/app/inicio").cookie(createdJwt))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));

        mockMvc.perform(post("/auth/login")
                        .with(csrf())
                        .param("email", "catador.s1@brewlab.co")
                        .param("password", "Catador2026!"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("desactivada")));
    }

    @Test
    void hu05_hu06_hu08_coffee_library_crud_isolation_null_integrity_and_roast_age() throws Exception {
        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint1DemoSeeder.DEMO_BARISTA_EMAIL, Sprint1DemoSeeder.DEMO_BARISTA_PASS);
        Cookie adminJwt = loginAndGetJwtCookie(
                Sprint1DemoSeeder.DEMO_ADMIN_EMAIL, Sprint1DemoSeeder.DEMO_ADMIN_PASS);

        User barista = userRepository.findByEmail(Sprint1DemoSeeder.DEMO_BARISTA_EMAIL);

        // HU-05: Registrar un nuevo café dejando humedad y densidad vacías (deben quedar null, nunca 0)
        MvcResult createResult = mockMvc.perform(post("/app/cafes")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveLot")
                        .param("code", "S1-GEISHA-01")
                        .param("name", "Finca Las Nubes — Geisha")
                        .param("country", "Colombia")
                        .param("region", "Cauca")
                        .param("variety", "Geisha")
                        .param("process", "Honey")
                        .param("altitudeMin", "1900")
                        .param("moisturePct", "")
                        .param("density", ""))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        List<CoffeeLot> geishaList = coffeeLotRepository.findAll(barista.getId(), "S1-GEISHA-01", false);
        assertEquals(1, geishaList.size());
        CoffeeLot geisha = geishaList.get(0);
        assertEquals("/app/cafes/lote?id=" + geisha.getId(), createResult.getResponse().getRedirectedUrl());
        assertNull(geisha.getMoisturePct(), "Campo vacío debe persistir como null, nunca 0");
        assertNull(geisha.getDensity(), "Campo vacío debe persistir como null, nunca 0");
        assertEquals(Formats.UNKNOWN, geisha.getMoistureDisplay());

        // HU-06: Búsqueda en /app/cafes y aislamiento (admin no ve cafés del barista)
        mockMvc.perform(get("/app/cafes").param("q", "Geisha").cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("sample-file")))
                .andExpect(content().string(containsString("Finca Las Nubes — Geisha")));

        mockMvc.perform(get("/app/cafes/lote").param("id", geisha.getId()).cookie(adminJwt))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/app/cafes"));

        // HU-08: Registrar lotes de tostión (hace 7 días, hoy y fecha futura) y verificar cálculo dinámico
        LocalDate today = LocalDate.now(clock);
        mockMvc.perform(post("/app/cafes")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveBatch")
                        .param("coffeeLotId", geisha.getId())
                        .param("batchCode", "T-S1-07D")
                        .param("roastDate", today.minusDays(7).toString())
                        .param("roastLevel", "Clara"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/app/cafes")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveBatch")
                        .param("coffeeLotId", geisha.getId())
                        .param("batchCode", "T-S1-FUT")
                        .param("roastDate", today.plusDays(2).toString())
                        .param("roastLevel", "Clara"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/app/cafes/lote").param("id", geisha.getId()).cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("7 días desde tostión")))
                .andExpect(content().string(containsString("Advertencia: fecha futura")));

        List<RoastBatch> batches = roastBatchRepository.findByCoffeeLot(barista.getId(), geisha.getId(), false);
        assertEquals(2, batches.size());
        RoastBatch futureBatch = batches.stream()
                .filter(b -> "T-S1-FUT".equals(b.getBatchCode()))
                .findFirst()
                .orElseThrow();
        assertEquals(RoastAge.Status.FUTURE_DATE, futureBatch.ageAt(today).getStatus());
    }

    @Test
    void hu07_equipment_and_water_profiles_crud_and_isolation() throws Exception {
        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint1DemoSeeder.DEMO_BARISTA_EMAIL, Sprint1DemoSeeder.DEMO_BARISTA_PASS);
        Cookie adminJwt = loginAndGetJwtCookie(
                Sprint1DemoSeeder.DEMO_ADMIN_EMAIL, Sprint1DemoSeeder.DEMO_ADMIN_PASS);

        User barista = userRepository.findByEmail(Sprint1DemoSeeder.DEMO_BARISTA_EMAIL);
        User admin = userRepository.findByEmail(Sprint1DemoSeeder.DEMO_ADMIN_EMAIL);

        // Registrar molino y perfil de agua como barista
        mockMvc.perform(post("/app/equipos")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveEquipment")
                        .param("type", "molino")
                        .param("name", "1Zpresso K-Ultra")
                        .param("brand", "1Zpresso")
                        .param("model", "K-Ultra")
                        .param("settingsScale", "Clics 0–100"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/app/equipos"));

        mockMvc.perform(post("/app/equipos")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveWater")
                        .param("name", "Agua Manantial S1")
                        .param("source", "Filtración")
                        .param("tdsPpm", "72")
                        .param("alkalinityKh", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/app/equipos"));

        mockMvc.perform(get("/app/equipos").cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("calibration-bench")))
                .andExpect(content().string(containsString("1Zpresso K-Ultra")))
                .andExpect(content().string(containsString("Agua Manantial S1")));

        // Aislamiento: admin no ve los equipos del barista y no puede eliminarlos
        mockMvc.perform(get("/app/equipos").cookie(adminJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("1Zpresso K-Ultra"))));

        Equipment kUltra = equipmentRepository.findAllByUser(barista.getId()).stream()
                .filter(e -> "1Zpresso K-Ultra".equals(e.getName()))
                .findFirst()
                .orElseThrow();
        WaterProfile springWater = waterProfileRepository.findAllByUser(barista.getId()).stream()
                .filter(w -> "Agua Manantial S1".equals(w.getName()))
                .findFirst()
                .orElseThrow();
        assertNull(springWater.getAlkalinityKh());

        // Intento de eliminación por otro usuario no surte efecto
        mockMvc.perform(post("/app/equipos")
                        .with(csrf())
                        .cookie(adminJwt)
                        .param("action", "deleteEquipment")
                        .param("equipmentId", kUltra.getId()))
                .andExpect(status().is3xxRedirection());
        assertNotNull(equipmentRepository.findById(barista.getId(), kUltra.getId()));
        assertEquals(0, equipmentRepository.findAllByUser(admin.getId()).size());
    }
}
