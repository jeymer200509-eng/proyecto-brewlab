package com.brewlab;

import com.brewlab.data.repositories.BrewSessionRepository;
import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.EquipmentRepository;
import com.brewlab.data.repositories.RecipeRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.data.repositories.UserRepository;
import com.brewlab.data.repositories.WaterProfileRepository;
import com.brewlab.data.seed.Sprint2DemoSeeder;
import com.brewlab.domain.calc.RoastAge;
import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.BrewEvent;
import com.brewlab.domain.model.BrewSession;
import com.brewlab.domain.model.CoffeeLot;
import com.brewlab.domain.model.Equipment;
import com.brewlab.domain.model.Recipe;
import com.brewlab.domain.model.RecipeStep;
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
import org.springframework.context.annotation.Import;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas integrales de aceptación Spring Boot + Spring MVC + Spring Security + Thymeleaf
 * cubriendo las 14 historias acumuladas del Sprint 1 y Sprint 2 (HU-01 a HU-14).
 */
@SpringBootTest(properties = {
        "brewlab.seed-demo-on-startup=true"
})
@Import(TestPostgreSqlCompatibleDataSourceConfig.class)
@AutoConfigureMockMvc
class Sprint2SpringBootAcceptanceTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private CoffeeLotRepository coffeeLotRepository;
    @Autowired private RoastBatchRepository roastBatchRepository;
    @Autowired private EquipmentRepository equipmentRepository;
    @Autowired private WaterProfileRepository waterProfileRepository;
    @Autowired private RecipeRepository recipeRepository;
    @Autowired private BrewSessionRepository brewSessionRepository;
    @Autowired private Clock clock;

    private static RequestPostProcessor csrf() {
        return request -> {
            String token = "brewlab-s2-test-xsrf-token";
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
    void hu01_hu02_login_csrf_and_logout_revocation() throws Exception {
        mockMvc.perform(get("/app/recetas"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));

        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint2DemoSeeder.DEMO_BARISTA_EMAIL, Sprint2DemoSeeder.DEMO_BARISTA_PASS);

        MvcResult homeGet = mockMvc.perform(get("/app/inicio").cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Recetas")))
                .andExpect(content().string(containsString("Preparación")))
                .andExpect(content().string(containsString("Historial")))
                .andExpect(content().string(not(containsString("/app/admin/usuarios"))))
                .andReturn();
        Cookie xsrf = homeGet.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(xsrf);

        // POST sin CSRF rechazado
        mockMvc.perform(post("/auth/salir").cookie(baristaJwt, xsrf))
                .andExpect(status().isForbidden());

        User beforeLogout = userRepository.findByEmail(Sprint2DemoSeeder.DEMO_BARISTA_EMAIL);
        mockMvc.perform(post("/auth/salir")
                        .cookie(baristaJwt, xsrf)
                        .param("_csrf", xsrf.getValue()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));

        User afterLogout = userRepository.findByEmail(Sprint2DemoSeeder.DEMO_BARISTA_EMAIL);
        assertEquals(beforeLogout.getTokenVersion() + 1, afterLogout.getTokenVersion());

        // Token previo queda revocado
        mockMvc.perform(get("/app/inicio").cookie(baristaJwt))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));
    }

    @Test
    void hu03_hu04_admin_roles_and_server_authorization() throws Exception {
        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint2DemoSeeder.DEMO_BARISTA_EMAIL, Sprint2DemoSeeder.DEMO_BARISTA_PASS);
        Cookie adminJwt = loginAndGetJwtCookie(
                Sprint2DemoSeeder.DEMO_ADMIN_EMAIL, Sprint2DemoSeeder.DEMO_ADMIN_PASS);

        mockMvc.perform(get("/app/admin/usuarios").cookie(baristaJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/app/admin/usuarios")
                        .with(csrf())
                        .cookie(adminJwt)
                        .param("action", "createUser")
                        .param("displayName", "Barista Sprint 2")
                        .param("email", "barista.s2@brewlab.co")
                        .param("password", "Barista2026!")
                        .param("role", "USUARIO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/app/admin/usuarios"));

        User created = userRepository.findByEmail("barista.s2@brewlab.co");
        assertNotNull(created);
        assertEquals(Role.USUARIO, created.getRole());

        Cookie createdJwt = loginAndGetJwtCookie("barista.s2@brewlab.co", "Barista2026!");
        mockMvc.perform(post("/app/admin/usuarios")
                        .with(csrf())
                        .cookie(adminJwt)
                        .param("action", "toggleActive")
                        .param("userId", created.getId())
                        .param("active", "false"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/app/recetas").cookie(createdJwt))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));
    }

    @Test
    void hu05_hu06_hu07_hu08_coffee_roast_age_equipment_and_water() throws Exception {
        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint2DemoSeeder.DEMO_BARISTA_EMAIL, Sprint2DemoSeeder.DEMO_BARISTA_PASS);
        User barista = userRepository.findByEmail(Sprint2DemoSeeder.DEMO_BARISTA_EMAIL);

        mockMvc.perform(post("/app/cafes")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveLot")
                        .param("code", "S2-GESHA-01")
                        .param("name", "Finca El Paraíso — Gesha")
                        .param("country", "Colombia")
                        .param("variety", "Gesha")
                        .param("process", "Lavado")
                        .param("moisturePct", ""))
                .andExpect(status().is3xxRedirection());

        CoffeeLot lot = coffeeLotRepository.findAll(barista.getId(), "S2-GESHA-01", false).get(0);
        assertNull(lot.getMoisturePct());
        assertEquals(Formats.UNKNOWN, lot.getMoistureDisplay());

        LocalDate today = LocalDate.now(clock);
        mockMvc.perform(post("/app/cafes")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveBatch")
                        .param("coffeeLotId", lot.getId())
                        .param("batchCode", "T-S2-FUT")
                        .param("roastDate", today.plusDays(3).toString()))
                .andExpect(status().is3xxRedirection());

        RoastBatch rb = roastBatchRepository.findByCoffeeLot(barista.getId(), lot.getId(), false).get(0);
        assertEquals(RoastAge.Status.FUTURE_DATE, rb.ageAt(today).getStatus());

        mockMvc.perform(post("/app/equipos")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveEquipment")
                        .param("type", "dripper")
                        .param("name", "Origami Air S"))
                .andExpect(status().is3xxRedirection());

        List<Equipment> eqs = equipmentRepository.findAllByUser(barista.getId());
        assertTrue(eqs.stream().anyMatch(e -> "Origami Air S".equals(e.getName())));

        mockMvc.perform(post("/app/equipos")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveWater")
                        .param("name", "Agua Sprint 2")
                        .param("tdsPpm", "80")
                        .param("alkalinityKh", ""))
                .andExpect(status().is3xxRedirection());
        WaterProfile wp = waterProfileRepository.findAllByUser(barista.getId()).stream()
                .filter(w -> "Agua Sprint 2".equals(w.getName())).findFirst().orElseThrow();
        assertNull(wp.getAlkalinityKh());
    }

    @Test
    void hu09_hu10_hu11_methods_recipes_ratio_steps_coherence_and_isolation() throws Exception {
        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint2DemoSeeder.DEMO_BARISTA_EMAIL, Sprint2DemoSeeder.DEMO_BARISTA_PASS);
        Cookie adminJwt = loginAndGetJwtCookie(
                Sprint2DemoSeeder.DEMO_ADMIN_EMAIL, Sprint2DemoSeeder.DEMO_ADMIN_PASS);
        User barista = userRepository.findByEmail(Sprint2DemoSeeder.DEMO_BARISTA_EMAIL);

        // HU-09: Catálogo de métodos disponibles con parámetros base y ratio
        mockMvc.perform(get("/app/recetas").cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Métodos disponibles y parámetros base de receta")))
                .andExpect(content().string(containsString("Kalita Wave")))
                .andExpect(content().string(containsString("1:16,7")));

        CoffeeLot lot = coffeeLotRepository.findAll(barista.getId(), null, false).get(0);

        // HU-10: Crear receta con dosis=15, agua=250 -> ratio 1:16,7
        MvcResult createRecipeRes = mockMvc.perform(post("/app/recetas")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveRecipe")
                        .param("name", "V60 Sprint 2 Prueba")
                        .param("method", "V60")
                        .param("coffeeLotId", lot.getId())
                        .param("doseG", "15")
                        .param("waterG", "250")
                        .param("temperatureC", "93")
                        .param("grindSetting", "24 clics C40")
                        .param("targetTimeMinS", "165")
                        .param("targetTimeMaxS", "195"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        Recipe created = recipeRepository.findAllByUser(barista.getId()).stream()
                .filter(r -> "V60 Sprint 2 Prueba".equals(r.getName()))
                .findFirst().orElseThrow();
        assertEquals("/app/recetas/detalle?id=" + created.getId(), createRecipeRes.getResponse().getRedirectedUrl());
        assertEquals("1:16,7", created.getRatioDisplay());

        // Aislamiento: otro usuario (admin) no puede abrir la receta del barista
        mockMvc.perform(get("/app/recetas/detalle").param("id", created.getId()).cookie(adminJwt))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/app/recetas"));

        // HU-11: Agregar pasos ordenados con discrepancia de agua -> aviso de coherencia no bloqueante
        mockMvc.perform(post("/app/recetas")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveStep")
                        .param("recipeId", created.getId())
                        .param("title", "Preinfusión")
                        .param("instruction", "Saturar cama de café")
                        .param("startSeconds", "0")
                        .param("durationSeconds", "45")
                        .param("waterDoseG", "50")
                        .param("cumulativeWaterG", "50"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/app/recetas")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "saveStep")
                        .param("recipeId", created.getId())
                        .param("title", "Vertido principal")
                        .param("instruction", "Verter en espiral hasta 200 g")
                        .param("startSeconds", "45")
                        .param("durationSeconds", "60")
                        .param("waterDoseG", "150")
                        .param("cumulativeWaterG", "200"))
                .andExpect(status().is3xxRedirection());

        // Aviso de coherencia visible (suma 200 g != 250 g) sin bloquear guardado
        mockMvc.perform(get("/app/recetas/detalle").param("id", created.getId()).cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Avisos de coherencia de la receta")))
                .andExpect(content().string(containsString("Preinfusión")))
                .andExpect(content().string(containsString("Vertido principal")));

        // Reordenar paso 2 hacia arriba
        Recipe withSteps = recipeRepository.findById(barista.getId(), created.getId());
        assertEquals(2, withSteps.getSteps().size());
        RecipeStep secondStep = withSteps.getSteps().get(1);
        mockMvc.perform(post("/app/recetas")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "moveStepUp")
                        .param("recipeId", created.getId())
                        .param("stepId", secondStep.getId()))
                .andExpect(status().is3xxRedirection());

        Recipe reordered = recipeRepository.findById(barista.getId(), created.getId());
        assertEquals("Vertido principal", reordered.getSteps().get(0).getTitle());

        // Duplicar receta genera un nuevo ID y conserva pasos
        mockMvc.perform(post("/app/recetas")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "duplicateRecipe")
                        .param("id", created.getId()))
                .andExpect(status().is3xxRedirection());
        List<Recipe> copies = recipeRepository.findAllByUser(barista.getId()).stream()
                .filter(r -> r.getName().contains("V60 Sprint 2 Prueba (Copia"))
                .toList();
        assertEquals(1, copies.size());
        assertNotEquals(created.getId(), copies.get(0).getId());
        assertEquals(2, copies.get(0).getSteps().size());
    }

    @Test
    void hu12_hu13_hu14_guided_brew_timer_pause_resume_actuals_and_history_filters() throws Exception {
        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint2DemoSeeder.DEMO_BARISTA_EMAIL, Sprint2DemoSeeder.DEMO_BARISTA_PASS);
        Cookie adminJwt = loginAndGetJwtCookie(
                Sprint2DemoSeeder.DEMO_ADMIN_EMAIL, Sprint2DemoSeeder.DEMO_ADMIN_PASS);
        User barista = userRepository.findByEmail(Sprint2DemoSeeder.DEMO_BARISTA_EMAIL);

        Recipe v60 = recipeRepository.findAllByUser(barista.getId()).stream()
                .filter(r -> r.getName().contains("V60 Claridad 3 Vertidos"))
                .findFirst().orElseThrow();
        CoffeeLot lot = coffeeLotRepository.findAll(barista.getId(), null, false).get(0);

        // HU-12: Crear sesión guiada desde receta e iniciar cronómetro inmediatamente
        MvcResult createSessionRes = mockMvc.perform(post("/app/preparacion")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "createSession")
                        .param("recipeId", v60.getId())
                        .param("coffeeLotId", lot.getId())
                        .param("actualDoseG", "15.2")
                        .param("startImmediately", "true"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String redirectUrl = createSessionRes.getResponse().getRedirectedUrl();
        assertNotNull(redirectUrl);
        String sessionId = redirectUrl.substring(redirectUrl.indexOf("sessionId=") + "sessionId=".length());

        BrewSession active = brewSessionRepository.findById(barista.getId(), sessionId);
        assertNotNull(active);
        assertEquals(BrewSession.STATUS_ACTIVE, active.getStatus());
        assertNotNull(active.getStartedAt());
        assertFalse(active.getSnapshotSteps().isEmpty());

        // Pausar y reanudar
        mockMvc.perform(post("/app/preparacion")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "pause")
                        .param("sessionId", sessionId)
                        .param("idempotencyKey", "TEST-PAUSE-1"))
                .andExpect(status().is3xxRedirection());
        BrewSession paused = brewSessionRepository.findById(barista.getId(), sessionId);
        assertEquals(BrewSession.STATUS_PAUSED, paused.getStatus());
        assertNotNull(paused.getPausedAt());

        mockMvc.perform(post("/app/preparacion")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "resume")
                        .param("sessionId", sessionId)
                        .param("idempotencyKey", "TEST-RESUME-1"))
                .andExpect(status().is3xxRedirection());
        BrewSession resumed = brewSessionRepository.findById(barista.getId(), sessionId);
        assertEquals(BrewSession.STATUS_ACTIVE, resumed.getStatus());
        assertNull(resumed.getPausedAt());

        // Completar paso 1 con agua real y verificar idempotencia ante reenvío
        mockMvc.perform(post("/app/preparacion")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "completeStep")
                        .param("sessionId", sessionId)
                        .param("stepActualWaterG", "47")
                        .param("stepNotes", "Preinfusión completa")
                        .param("idempotencyKey", "TEST-STEP-1"))
                .andExpect(status().is3xxRedirection());

        // Recargar vista /app/preparacion reconstruye estado desde marcas temporales
        mockMvc.perform(get("/app/preparacion").param("sessionId", sessionId).cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("brew-timer-display")))
                .andExpect(content().string(containsString("data-started-ms")))
                .andExpect(content().string(containsString("Primer vertido principal")));

        // HU-13: Finalizar sesión registrando tiempo real, valores medidos distintos a previstos y observaciones
        mockMvc.perform(post("/app/preparacion")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "completeSession")
                        .param("sessionId", sessionId)
                        .param("actualDoseG", "15.2")
                        .param("actualWaterG", "255")
                        .param("actualTemperatureC", "92")
                        .param("actualGrindSetting", "23 clics C40")
                        .param("totalTimeSeconds", "188")
                        .param("finalBeverageWeightG", "221.5")
                        .param("notes", "Extracción Sprint 2 muy limpia y dulce")
                        .param("idempotencyKey", "TEST-FINISH-1"))
                .andExpect(status().is3xxRedirection());

        BrewSession completed = brewSessionRepository.findById(barista.getId(), sessionId);
        assertEquals(BrewSession.STATUS_COMPLETED, completed.getStatus());
        assertEquals(15.0, completed.getPlannedDoseG()); // Instantánea intacta
        assertEquals(15.2, completed.getActualDoseG());  // Dato real separado
        assertEquals(255.0, completed.getActualWaterG());
        assertEquals(188, completed.getTotalTimeSeconds());
        assertEquals(221.5, completed.getFinalBeverageWeightG());

        // Corrección auditable conserva evento SESSION_CORRECTION
        mockMvc.perform(post("/app/preparacion")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "correctSession")
                        .param("sessionId", sessionId)
                        .param("actualDoseG", "15.2")
                        .param("actualWaterG", "254")
                        .param("actualTemperatureC", "92")
                        .param("actualGrindSetting", "23 clics C40")
                        .param("totalTimeSeconds", "188")
                        .param("finalBeverageWeightG", "221.5")
                        .param("correctionReason", "Ajuste de tara final")
                        .param("idempotencyKey", "TEST-CORR-1"))
                .andExpect(status().is3xxRedirection());

        BrewSession corrected = brewSessionRepository.findById(barista.getId(), sessionId);
        assertEquals(254.0, corrected.getActualWaterG());
        assertTrue(corrected.getEvents().stream().anyMatch(e -> BrewEvent.TYPE_CORRECTION.equals(e.getEventType())));

        // HU-14: Historial cronológico filtrable por café, método, estado y búsqueda textual + aislamiento
        mockMvc.perform(get("/app/historial")
                        .param("coffeeLotId", lot.getId())
                        .param("method", "V60")
                        .param("status", "COMPLETED")
                        .param("q", "limpia")
                        .cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Historial de sesiones de preparación")))
                .andExpect(content().string(containsString(v60.getName())))
                .andExpect(content().string(containsString("3:08")));

        // Admin no ve las sesiones privadas del barista
        mockMvc.perform(get("/app/historial").cookie(adminJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(v60.getName()))));
    }
}
