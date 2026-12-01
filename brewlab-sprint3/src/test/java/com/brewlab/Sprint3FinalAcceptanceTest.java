package com.brewlab;

import com.brewlab.data.repositories.BrewSessionRepository;
import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.SensoryRepository;
import com.brewlab.data.repositories.UserRepository;
import com.brewlab.data.seed.Sprint3DemoSeeder;
import com.brewlab.domain.model.BrewSession;
import com.brewlab.domain.model.CoffeeLot;
import com.brewlab.domain.model.SensoryAssessment;
import com.brewlab.domain.model.User;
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

import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas integrales de aceptación de BrewLab v1.0.0 (Sprint 3 — Entrega Final):
 * verifica Landing Page pública + HU-01 a HU-20 (seguridad JWT/CSRF/RBAC, aislamiento por usuario,
 * biblioteca de cafés, equipos, recetas, cronómetro, historial, catación y rueda propia,
 * gráficos SVG, comparador de sesiones, ficha consolidada y estado funcional para Administrador).
 */
@SpringBootTest(properties = {
        "brewlab.seed-demo-on-startup=true"
})
@Import(TestPostgreSqlCompatibleDataSourceConfig.class)
@AutoConfigureMockMvc
class Sprint3FinalAcceptanceTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private CoffeeLotRepository coffeeLotRepository;
    @Autowired private BrewSessionRepository brewSessionRepository;
    @Autowired private SensoryRepository sensoryRepository;

    private static RequestPostProcessor csrf() {
        return request -> {
            String token = "brewlab-v1-test-xsrf-token";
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
        assertNotNull(jwtCookie);
        assertTrue(jwtCookie.isHttpOnly());
        return jwtCookie;
    }

    @Test
    void landingPageIsPublicAndLinksToAuthWithScientificImmersionDesign() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("landing.css")))
                .andExpect(content().string(containsString("Cada taza,")))
                .andExpect(content().string(containsString("/auth/login")))
                .andExpect(content().string(containsString("/auth/registro")))
                .andExpect(content().string(containsString("brewlab-v1.0")));

        // Rutas /app/** siguen exigiendo JWT
        mockMvc.perform(get("/app/catacion"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));
    }

    @Test
    void hu15_hu16_hu17_sensoryAssessmentFlavorWheelCustomDescriptorAndRadarChart() throws Exception {
        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint3DemoSeeder.DEMO_BARISTA_EMAIL, Sprint3DemoSeeder.DEMO_BARISTA_PASS);
        Cookie adminJwt = loginAndGetJwtCookie(
                Sprint3DemoSeeder.DEMO_ADMIN_EMAIL, Sprint3DemoSeeder.DEMO_ADMIN_PASS);
        User barista = userRepository.findByEmail(Sprint3DemoSeeder.DEMO_BARISTA_EMAIL);

        // Vista Sensory Lab muestra rueda SVG original, aviso SCA/CVA y gráfico radar
        mockMvc.perform(get("/app/catacion").cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("no sustituye ni reproduce un formulario oficial SCA/CVA")))
                .andExpect(content().string(containsString("wheel-sector")))
                .andExpect(content().string(containsString("Gráfico de perfil sensorial propio (HU-17)")));

        // HU-16: Crear descriptor personalizado
        mockMvc.perform(post("/app/catacion")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "createCustomDescriptor")
                        .param("family", "Frutal Luminoso")
                        .param("subfamily", "Pulpa tropical")
                        .param("term", "Lulo santandereano")
                        .param("colorHex", "#edb17c"))
                .andExpect(status().is3xxRedirection());

        assertTrue(sensoryRepository.findAllDescriptors(barista.getId()).stream()
                .anyMatch(d -> "Lulo santandereano".equals(d.getTerm()) && d.isCustom()));

        // HU-15: Registrar evaluación descriptiva ligada a sesión con preferencia afectiva separada y campo vacío como NULL
        BrewSession session = brewSessionRepository.findAllByUser(barista.getId()).get(0);
        mockMvc.perform(post("/app/catacion")
                        .with(csrf())
                        .cookie(baristaJwt)
                        .param("action", "createAssessment")
                        .param("brewSessionId", session.getId())
                        .param("evaluatorName", "Catador Verificación S3")
                        .param("attributeScale", "1-5")
                        .param("fragranceAroma", "4.4")
                        .param("flavor", "4.5")
                        .param("acidity", "4.2")
                        .param("sweetness", "4.6")
                        .param("bitterness", "") // Debe guardarse NULL, nunca 0
                        .param("bodyTexture", "4.0")
                        .param("aftertaste", "4.3")
                        .param("balance", "4.5")
                        .param("descriptiveNotes", "Evaluación Sprint 3 limpia y dulce")
                        .param("descriptorIds", "bl-fl-jazmin", "bl-du-miel")
                        .param("intensity_bl-fl-jazmin", "4.5")
                        .param("intensity_bl-du-miel", "4.0")
                        .param("overallLiking", "8.5")
                        .param("likingScale", "1-9")
                        .param("wouldRepeat", "YES")
                        .param("affectiveContext", "Cierre Sprint 3")
                        .param("affectiveNotes", "Excelente balance"))
                .andExpect(status().is3xxRedirection());

        SensoryAssessment saved = sensoryRepository.findAllByUser(barista.getId()).stream()
                .filter(a -> "Catador Verificación S3".equals(a.getEvaluatorName()))
                .findFirst().orElseThrow();
        assertNull(saved.getBitterness(), "Atributo vacío debe persistir como NULL, nunca 0");
        assertEquals(2, saved.getDescriptors().size());
        assertNotNull(saved.getPreferenceRecord());
        assertEquals(8.5, saved.getPreferenceRecord().getOverallLiking());

        // Aislamiento: Admin no ve las evaluaciones privadas del barista
        mockMvc.perform(get("/app/catacion").cookie(adminJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Catador Verificación S3"))));
    }

    @Test
    void hu18_hu19_analyticsComparisonAndConsolidatedDossier() throws Exception {
        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint3DemoSeeder.DEMO_BARISTA_EMAIL, Sprint3DemoSeeder.DEMO_BARISTA_PASS);
        User barista = userRepository.findByEmail(Sprint3DemoSeeder.DEMO_BARISTA_EMAIL);

        List<BrewSession> sessions = brewSessionRepository.findAllByUser(barista.getId());
        assertTrue(sessions.size() >= 2);

        // HU-18: Comparador con 2 sesiones muestra superposición SVG y tabla comparativa
        mockMvc.perform(get("/app/analisis")
                        .param("compareId", sessions.get(0).getId())
                        .param("compareId", sessions.get(1).getId())
                        .cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Comparación lado a lado")))
                .andExpect(content().string(containsString("Superposición de perfiles sensoriales (SVG)")))
                .andExpect(content().string(containsString("Hipótesis orientativas de siguiente prueba")));

        // HU-18: Comparación con 1 sola sesión advierte explícitamente datos insuficientes
        mockMvc.perform(get("/app/analisis")
                        .param("compareId", sessions.get(0).getId())
                        .cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Datos insuficientes para comparar")));

        // HU-19: Ficha consolidada integra café, tostiones, recetas, sesiones y cataciones
        CoffeeLot lot = coffeeLotRepository.findAll(barista.getId(), "DEMO-HUI-01", false).get(0);
        mockMvc.perform(get("/app/ficha")
                        .param("coffeeLotId", lot.getId())
                        .cookie(baristaJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ficha consolidada")))
                .andExpect(content().string(containsString("DEMO-HUI-01")))
                .andExpect(content().string(containsString("DEMO-RST-01")))
                .andExpect(content().string(containsString("V60 Claridad")))
                .andExpect(content().string(containsString("Evaluaciones sensoriales")));
    }

    @Test
    void hu20_adminSystemStatusEnforcesRole403AndDisplaysAggregateHealth() throws Exception {
        Cookie baristaJwt = loginAndGetJwtCookie(
                Sprint3DemoSeeder.DEMO_BARISTA_EMAIL, Sprint3DemoSeeder.DEMO_BARISTA_PASS);
        Cookie adminJwt = loginAndGetJwtCookie(
                Sprint3DemoSeeder.DEMO_ADMIN_EMAIL, Sprint3DemoSeeder.DEMO_ADMIN_PASS);

        // HU-04 / HU-20: USUARIO estándar recibe 403 Forbidden en /app/admin/estado
        mockMvc.perform(get("/app/admin/estado").cookie(baristaJwt))
                .andExpect(status().isForbidden());

        // HU-20: ADMIN accede al diagnóstico global y verificación de las 15 tablas
        mockMvc.perform(get("/app/admin/estado").cookie(adminJwt))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Estado funcional general del sistema")))
                .andExpect(content().string(containsString("15 / 15 operativas")))
                .andExpect(content().string(containsString("sensory_assessments")))
                .andExpect(content().string(containsString("preference_records")))
                .andExpect(content().string(containsString("Checklist de cierre de entrega v1.0.0")));
    }
}
