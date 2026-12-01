package com.brewlab.data.seed;

import com.brewlab.data.repositories.BrewSessionRepository;
import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.EquipmentRepository;
import com.brewlab.data.repositories.RecipeRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.data.repositories.SensoryRepository;
import com.brewlab.data.repositories.UserRepository;
import com.brewlab.data.repositories.WaterProfileRepository;
import com.brewlab.domain.Ids;
import com.brewlab.domain.catalog.BrewMethodCatalog;
import com.brewlab.domain.model.AssessmentDescriptor;
import com.brewlab.domain.model.BrewEvent;
import com.brewlab.domain.model.BrewSession;
import com.brewlab.domain.model.CoffeeLot;
import com.brewlab.domain.model.Equipment;
import com.brewlab.domain.model.PreferenceRecord;
import com.brewlab.domain.model.Recipe;
import com.brewlab.domain.model.RecipeStep;
import com.brewlab.domain.model.RoastBatch;
import com.brewlab.domain.model.Role;
import com.brewlab.domain.model.SensoryAssessment;
import com.brewlab.domain.model.User;
import com.brewlab.domain.model.WaterProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Siembra idempotente para demostración académica de BrewLab v1.0.0 (Sprints 1, 2 y 3).
 * Todos los datos de ejemplo se marcan explícitamente con {@code [DEMO]} (Ley 1581 de 2012).
 */
@Component
public class Sprint3DemoSeeder implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(Sprint3DemoSeeder.class);

    public static final String DEMO_ADMIN_EMAIL = "admin@brewlab.co";
    public static final String DEMO_ADMIN_PASS = "AdminBrew2026!";
    public static final String DEMO_BARISTA_EMAIL = "barista@brewlab.co";
    public static final String DEMO_BARISTA_PASS = "CafeEspecial2026!";

    private final UserRepository userRepository;
    private final CoffeeLotRepository coffeeLotRepository;
    private final RoastBatchRepository roastBatchRepository;
    private final EquipmentRepository equipmentRepository;
    private final WaterProfileRepository waterProfileRepository;
    private final RecipeRepository recipeRepository;
    private final BrewSessionRepository brewSessionRepository;
    private final SensoryRepository sensoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final boolean seedOnStartup;

    public Sprint3DemoSeeder(UserRepository userRepository,
                             CoffeeLotRepository coffeeLotRepository,
                             RoastBatchRepository roastBatchRepository,
                             EquipmentRepository equipmentRepository,
                             WaterProfileRepository waterProfileRepository,
                             RecipeRepository recipeRepository,
                             BrewSessionRepository brewSessionRepository,
                             SensoryRepository sensoryRepository,
                             PasswordEncoder passwordEncoder,
                             Clock clock,
                             @Value("${brewlab.seed-demo-on-startup:true}") boolean seedOnStartup) {
        this.userRepository = userRepository;
        this.coffeeLotRepository = coffeeLotRepository;
        this.roastBatchRepository = roastBatchRepository;
        this.equipmentRepository = equipmentRepository;
        this.waterProfileRepository = waterProfileRepository;
        this.recipeRepository = recipeRepository;
        this.brewSessionRepository = brewSessionRepository;
        this.sensoryRepository = sensoryRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.seedOnStartup = seedOnStartup;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!seedOnStartup) {
            return;
        }
        try {
            seedIfEmpty(LocalDate.now(clock), Instant.now(clock));
        } catch (RuntimeException ex) {
            LOG.warn("No se pudo ejecutar la siembra inicial. Verifica que la base de datos y las 15 tablas existan en PostgreSQL externo: {}",
                    ex.getMessage());
        }
    }

    public void seedIfEmpty(LocalDate today, Instant now) {
        sensoryRepository.seedDefaultTaxonomyIfNeeded();

        if (userRepository.findByEmail(DEMO_ADMIN_EMAIL) == null) {
            userRepository.create(
                    Ids.newId(),
                    DEMO_ADMIN_EMAIL,
                    "Administrador Demo",
                    passwordEncoder.encode(DEMO_ADMIN_PASS),
                    Role.ADMIN,
                    true,
                    true,
                    now
            );
        }

        User barista = userRepository.findByEmail(DEMO_BARISTA_EMAIL);
        if (barista == null) {
            barista = userRepository.create(
                    Ids.newId(),
                    DEMO_BARISTA_EMAIL,
                    "Valentina Ríos [DEMO]",
                    passwordEncoder.encode(DEMO_BARISTA_PASS),
                    Role.USUARIO,
                    true,
                    true,
                    now
            );
            seedFullWorkspaceForUser(barista.getId(), today, now);
        }
    }

    public void seedFullWorkspaceForUser(String userId, LocalDate today, Instant now) {
        String lot1Id = Ids.newId();
        coffeeLotRepository.create(new CoffeeLot(
                lot1Id, userId, "DEMO-HUI-01", "[DEMO] Finca El Diviso — Pink Bourbon",
                "Colombia", "Huila", "Pitalito", "El Diviso", "Familia Lasso",
                "Coffea arabica", "Pink Bourbon", "Lavado con oxidación térmica",
                1820, 1900, "2026-A", today.minusDays(14),
                10.8, 712.0, "Malla 16-17",
                "Lote de demostración académica: perfil floral y cítrico.", true, null, now, now
        ));

        String batch1Id = Ids.newId();
        roastBatchRepository.create(new RoastBatch(
                batch1Id, userId, lot1Id, "DEMO-RST-01",
                today.minusDays(9), "Clara", "Taller Demo BrewLab", "Ikawa Pro V3",
                "[DEMO] Tueste claro para métodos filtrados.",
                12.9, null, null, null, 250.0,
                true, null, now, now
        ));
        String batch2Id = Ids.newId();
        roastBatchRepository.create(new RoastBatch(
                batch2Id, userId, lot1Id, "DEMO-RST-02",
                today.minusDays(3), "Media-Clara", "Taller Demo BrewLab", "Loring S7",
                "[DEMO] Tueste medio-claro con mayor desarrollo de dulzor.",
                13.8, 68.0, null, null, 250.0,
                true, null, now, now
        ));

        String lot2Id = Ids.newId();
        coffeeLotRepository.create(new CoffeeLot(
                lot2Id, userId, "DEMO-SANT-02", "[DEMO] Mesa de los Santos — Caturra",
                "Colombia", "Santander", "Los Santos", "Hacienda El Roble", "Productor Demo",
                "Coffea arabica", "Caturra", "Natural",
                1650, 1750, "2026-B", today.minusDays(5),
                null, null, null,
                "Humedad y densidad sin medir (se muestran como —).", true, null, now, now
        ));
        String batch3Id = Ids.newId();
        roastBatchRepository.create(new RoastBatch(
                batch3Id, userId, lot2Id, "DEMO-RST-03",
                today, "Media", "Taller Demo BrewLab", "Probatone 5",
                "[DEMO] Tueste del día para verificar edad = 0 días.",
                14.2, null, null, null, 500.0,
                true, null, now, now
        ));

        String grinderId = Ids.newId();
        equipmentRepository.create(new Equipment(
                grinderId, userId, "molino", "Comandante", "C40 MK4",
                "[DEMO] Comandante C40 MK4", "Clics 1–40 (eje estándar)", "Muelas Nitro Blade",
                true, now, now
        ));
        String v60Id = Ids.newId();
        equipmentRepository.create(new Equipment(
                v60Id, userId, "dripper", "Hario", "V60 02",
                "[DEMO] Hario V60 02 Cerámica", "Filtros cónicos 02", "Método de filtrado por goteo",
                true, now, now
        ));
        String scaleId = Ids.newId();
        equipmentRepository.create(new Equipment(
                scaleId, userId, "balanza", "Acaia", "Pearl",
                "[DEMO] Balanza de precisión 0,1 g", "Resolución 0,1 g + cronómetro", null,
                true, now, now
        ));

        String waterId = Ids.newId();
        waterProfileRepository.create(new WaterProfile(
                waterId, userId, "[DEMO] Agua Filtrada Laboratorio", "Ósmosis + remineralización",
                85.0, 52.0, null, "Mg 12 mg/L, Ca 18 mg/L",
                today.minusDays(5), "Alcalinidad no medida (se conserva como —).", true, now, now
        ));

        // Recetas Demo (HU-09..HU-11)
        String v60RecipeId = Ids.newId();
        List<RecipeStep> v60Steps = BrewMethodCatalog.findByCode("v60").instantiateSteps(v60RecipeId);
        Recipe v60Recipe = new Recipe(
                v60RecipeId, userId, "[DEMO] V60 Claridad 3 Vertidos", "V60",
                lot1Id, batch1Id, 15.0, 250.0, 93.0, "24 clics Comandante C40",
                165, 195, List.of(grinderId, v60Id, scaleId), waterId,
                "Receta ilustrativa editable para explorar acidez cítrica y claridad.",
                1, true, v60Steps, now.minusSeconds(10800), now.minusSeconds(10800)
        );
        recipeRepository.create(v60Recipe);

        String aeroRecipeId = Ids.newId();
        List<RecipeStep> aeroSteps = BrewMethodCatalog.findByCode("aeropress").instantiateSteps(aeroRecipeId);
        Recipe aeroRecipe = new Recipe(
                aeroRecipeId, userId, "[DEMO] AeroPress Dulzor Balanceado", "AeroPress",
                lot2Id, batch3Id, 14.0, 210.0, 90.0, "20 clics Comandante C40",
                105, 135, List.of(grinderId, scaleId), waterId,
                "Receta ilustrativa editable de inmersión y presión suave.",
                1, true, aeroSteps, now.minusSeconds(7200), now.minusSeconds(7200)
        );
        recipeRepository.create(aeroRecipe);

        // Sesión 1 (Pink Bourbon · V60 · 24 clics)
        Instant s1Start = now.minusSeconds(9000);
        Instant s1End = s1Start.plusSeconds(182);
        String s1Id = Ids.newId();
        List<BrewEvent> s1Events = List.of(
                new BrewEvent(Ids.newId(), s1Id, null, null, BrewEvent.TYPE_STARTED, s1Start, 0L, 250.0, null, "DEMO-START-1", "Inicio de cronómetro"),
                new BrewEvent(Ids.newId(), s1Id, v60Steps.get(0).getId(), 1, BrewEvent.TYPE_STEP_COMPLETED, s1Start.plusSeconds(44), 44000L, 45.0, 46.0, "DEMO-STEP-1", "Preinfusión homogénea"),
                new BrewEvent(Ids.newId(), s1Id, v60Steps.get(1).getId(), 2, BrewEvent.TYPE_STEP_COMPLETED, s1Start.plusSeconds(91), 91000L, 150.0, 151.0, "DEMO-STEP-2", "Flujo estable"),
                new BrewEvent(Ids.newId(), s1Id, v60Steps.get(2).getId(), 3, BrewEvent.TYPE_STEP_COMPLETED, s1Start.plusSeconds(136), 136000L, 250.0, 252.0, "DEMO-STEP-3", "Cama nivelada"),
                new BrewEvent(Ids.newId(), s1Id, null, null, BrewEvent.TYPE_COMPLETED, s1End, 182000L, 250.0, 252.0, "DEMO-END-1", "[DEMO] Drenaje limpio a 3:02; aroma floral marcado.")
        );
        brewSessionRepository.create(new BrewSession(
                s1Id, userId, v60RecipeId, lot1Id, batch1Id, waterId, List.of(grinderId, v60Id, scaleId),
                BrewSession.STATUS_COMPLETED, s1Start, null, 0L, s1End,
                v60Recipe.getName(), v60Recipe.getMethod(),
                15.0, 250.0, 93.0, "24 clics Comandante C40", 165, 195,
                BrewSession.serializeStepsSnapshot(v60Steps),
                15.0, 250.0, 93.0, "24 clics Comandante C40", 182, 218.0,
                "[DEMO] Drenaje limpio a 3:02; aroma floral marcado.",
                true, s1Events, s1Start, s1End
        ));

        // Sesión 2 (MISMO café Pink Bourbon · V60 · solo molienda más fina 22 clics -> ideal para HU-18)
        Instant s2Start = now.minusSeconds(5400);
        Instant s2End = s2Start.plusSeconds(198);
        String s2Id = Ids.newId();
        List<BrewEvent> s2Events = List.of(
                new BrewEvent(Ids.newId(), s2Id, null, null, BrewEvent.TYPE_STARTED, s2Start, 0L, 250.0, null, "DEMO-START-2", "Inicio de cronómetro"),
                new BrewEvent(Ids.newId(), s2Id, v60Steps.get(0).getId(), 1, BrewEvent.TYPE_STEP_COMPLETED, s2Start.plusSeconds(45), 45000L, 45.0, 45.0, "DEMO-STEP-2-1", "Preinfusión controlada"),
                new BrewEvent(Ids.newId(), s2Id, null, null, BrewEvent.TYPE_COMPLETED, s2End, 198000L, 250.0, 250.0, "DEMO-END-2", "[DEMO] Ensayo con molienda 22 clics: mayor dulzor y cuerpo.")
        );
        brewSessionRepository.create(new BrewSession(
                s2Id, userId, v60RecipeId, lot1Id, batch1Id, waterId, List.of(grinderId, v60Id, scaleId),
                BrewSession.STATUS_COMPLETED, s2Start, null, 0L, s2End,
                "[DEMO] V60 Claridad — Ensayo 22 clics", v60Recipe.getMethod(),
                15.0, 250.0, 93.0, "22 clics Comandante C40", 165, 195,
                BrewSession.serializeStepsSnapshot(v60Steps),
                15.0, 250.0, 93.0, "22 clics Comandante C40", 198, 215.0,
                "[DEMO] Ensayo controlando una sola variable (molienda 22 clics): mayor dulzor y textura sedosa.",
                true, s2Events, s2Start, s2End
        ));

        // Sesión 3 (Caturra · AeroPress)
        Instant s3Start = now.minusSeconds(2400);
        Instant s3End = s3Start.plusSeconds(124);
        String s3Id = Ids.newId();
        brewSessionRepository.create(new BrewSession(
                s3Id, userId, aeroRecipeId, lot2Id, batch3Id, waterId, List.of(grinderId, scaleId),
                BrewSession.STATUS_COMPLETED, s3Start, null, 0L, s3End,
                aeroRecipe.getName(), aeroRecipe.getMethod(),
                14.0, 210.0, 90.0, "20 clics Comandante C40", 105, 135,
                BrewSession.serializeStepsSnapshot(aeroSteps),
                14.0, 210.0, 90.0, "20 clics Comandante C40", 124, null,
                "[DEMO] Prensado constante; cuerpo sedoso (peso bebida sin medir = —).",
                true, List.of(
                        new BrewEvent(Ids.newId(), s3Id, null, null, BrewEvent.TYPE_STARTED, s3Start, 0L, 210.0, null, "DEMO-START-3", "Inicio"),
                        new BrewEvent(Ids.newId(), s3Id, null, null, BrewEvent.TYPE_COMPLETED, s3End, 124000L, 210.0, 210.0, "DEMO-END-3", "Finalizada")
                ), s3Start, s3End
        ));

        // Evaluaciones Sensoriales Demo vinculadas a Sesión 1 y Sesión 2 (HU-15, HU-16, HU-17, HU-18, HU-19)
        String a1Id = Ids.newId();
        sensoryRepository.createAssessment(new SensoryAssessment(
                a1Id, userId, lot1Id, batch1Id, s1Id,
                "Valentina Ríos [DEMO]", today, "1-5",
                4.3, 4.1, 4.4, 3.8, 1.5, 3.3, 4.0, 4.1,
                "[DEMO] Taza brillante y floral, acidez cítrica marcada y final limpio.",
                true,
                List.of(
                        new AssessmentDescriptor(Ids.newId(), a1Id, "bl-fl-jazmin", 4.2, "1-5", "Muy nítido en fragancia", null),
                        new AssessmentDescriptor(Ids.newId(), a1Id, "bl-fr-mandarina", 4.0, "1-5", "Acidez jugosa", null),
                        new AssessmentDescriptor(Ids.newId(), a1Id, "bl-du-panela", 3.5, "1-5", "Presente al enfriar", null)
                ),
                new PreferenceRecord(Ids.newId(), a1Id, userId, 8.0, "1-9", "YES",
                        "Catación matutina de laboratorio", "Perfil muy limpio, probar afinar 2 clics para más dulzor.", now.minusSeconds(8000)),
                now.minusSeconds(8000), now.minusSeconds(8000)
        ));

        String a2Id = Ids.newId();
        sensoryRepository.createAssessment(new SensoryAssessment(
                a2Id, userId, lot1Id, batch1Id, s2Id,
                "Valentina Ríos [DEMO]", today, "1-5",
                4.5, 4.5, 4.0, 4.6, 1.9, 4.1, 4.4, 4.6,
                "[DEMO] Con 22 clics aumentó el dulzor tipo miel y el cuerpo sin perder claridad floral.",
                true,
                List.of(
                        new AssessmentDescriptor(Ids.newId(), a2Id, "bl-fl-jazmin", 4.0, "1-5", "Aroma elegante", null),
                        new AssessmentDescriptor(Ids.newId(), a2Id, "bl-fr-durazno", 4.3, "1-5", "Fruta madura en sabor", null),
                        new AssessmentDescriptor(Ids.newId(), a2Id, "bl-du-miel", 4.5, "1-5", "Posgusto dulce prolongado", null)
                ),
                new PreferenceRecord(Ids.newId(), a2Id, userId, 8.7, "1-9", "YES",
                        "Comparación controlada molienda 24 vs 22 clics", "Mejor balance general respecto a la sesión anterior.", now.minusSeconds(4800)),
                now.minusSeconds(4800), now.minusSeconds(4800)
        ));
    }
}
