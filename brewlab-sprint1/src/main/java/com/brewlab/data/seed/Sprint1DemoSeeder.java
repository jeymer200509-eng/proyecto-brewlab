package com.brewlab.data.seed;

import com.brewlab.data.repositories.CoffeeLotRepository;
import com.brewlab.data.repositories.EquipmentRepository;
import com.brewlab.data.repositories.RoastBatchRepository;
import com.brewlab.data.repositories.UserRepository;
import com.brewlab.data.repositories.WaterProfileRepository;
import com.brewlab.domain.Ids;
import com.brewlab.domain.model.CoffeeLot;
import com.brewlab.domain.model.Equipment;
import com.brewlab.domain.model.RoastBatch;
import com.brewlab.domain.model.Role;
import com.brewlab.domain.model.User;
import com.brewlab.domain.model.WaterProfile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Siembra idempotente al iniciar la aplicación Spring Boot con cuentas de demostración académica
 * y biblioteca inicial del Sprint 1 (Ley 1581 de 2012: datos ficticios marcados con {@code [DEMO]}).
 */
@Component
public class Sprint1DemoSeeder implements ApplicationRunner {
    public static final String DEMO_ADMIN_EMAIL = "admin@brewlab.co";
    public static final String DEMO_ADMIN_PASS = "AdminBrew2026!";
    public static final String DEMO_BARISTA_EMAIL = "barista@brewlab.co";
    public static final String DEMO_BARISTA_PASS = "CafeEspecial2026!";

    private final UserRepository userRepository;
    private final CoffeeLotRepository coffeeLotRepository;
    private final RoastBatchRepository roastBatchRepository;
    private final EquipmentRepository equipmentRepository;
    private final WaterProfileRepository waterProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final boolean seedOnStartup;

    public Sprint1DemoSeeder(UserRepository userRepository,
                             CoffeeLotRepository coffeeLotRepository,
                             RoastBatchRepository roastBatchRepository,
                             EquipmentRepository equipmentRepository,
                             WaterProfileRepository waterProfileRepository,
                             PasswordEncoder passwordEncoder,
                             Clock clock,
                             @Value("${brewlab.seed-demo-on-startup:false}") boolean seedOnStartup) {
        this.userRepository = userRepository;
        this.coffeeLotRepository = coffeeLotRepository;
        this.roastBatchRepository = roastBatchRepository;
        this.equipmentRepository = equipmentRepository;
        this.waterProfileRepository = waterProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.seedOnStartup = seedOnStartup;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (seedOnStartup) {
            seedIfEmpty(LocalDate.now(clock), Instant.now(clock));
        }
    }

    public void seedIfEmpty(LocalDate today, Instant now) {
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
            seedLibraryForUser(barista.getId(), today, now);
        }
    }

    public void seedLibraryForUser(String userId, LocalDate today, Instant now) {
        String lot1Id = Ids.newId();
        coffeeLotRepository.create(new CoffeeLot(
                lot1Id, userId, "DEMO-HUI-01", "[DEMO] Finca El Diviso — Pink Bourbon",
                "Colombia", "Huila", "Pitalito", "El Diviso", "Familia Lasso",
                "Coffea arabica", "Pink Bourbon", "Lavado con oxidación térmica",
                Integer.valueOf(1820), Integer.valueOf(1900), "2026-A", today.minusDays(14),
                Double.valueOf(10.8), Double.valueOf(712.0), "Malla 16-17",
                "Lote de demostración académica: perfil floral y cítrico.", true, null, now, now
        ));

        roastBatchRepository.create(new RoastBatch(
                Ids.newId(), userId, lot1Id, "DEMO-RST-01",
                today.minusDays(9), "Clara", "Taller Demo BrewLab", "Ikawa Pro V3",
                "[DEMO] Tueste claro para métodos filtrados.",
                Double.valueOf(12.9), null, null, null, Double.valueOf(250.0),
                true, null, now, now
        ));
        roastBatchRepository.create(new RoastBatch(
                Ids.newId(), userId, lot1Id, "DEMO-RST-02",
                today.minusDays(3), "Media-Clara", "Taller Demo BrewLab", "Loring S7",
                "[DEMO] Tueste medio-claro con mayor desarrollo de dulzor.",
                Double.valueOf(13.8), Double.valueOf(68.0), null, null, Double.valueOf(250.0),
                true, null, now, now
        ));

        String lot2Id = Ids.newId();
        coffeeLotRepository.create(new CoffeeLot(
                lot2Id, userId, "DEMO-SANT-02", "[DEMO] Mesa de los Santos — Caturra",
                "Colombia", "Santander", "Los Santos", "Hacienda El Roble", "Productor Demo",
                "Coffea arabica", "Caturra", "Natural",
                Integer.valueOf(1650), Integer.valueOf(1750), "2026-B", today.minusDays(5),
                null, null, null,
                "Humedad y densidad sin medir (se muestran como —).", true, null, now, now
        ));
        roastBatchRepository.create(new RoastBatch(
                Ids.newId(), userId, lot2Id, "DEMO-RST-03",
                today, "Media", "Taller Demo BrewLab", "Probatone 5",
                "[DEMO] Tueste del día para verificar edad = 0 días.",
                Double.valueOf(14.2), null, null, null, Double.valueOf(500.0),
                true, null, now, now
        ));

        equipmentRepository.create(new Equipment(
                Ids.newId(), userId, "molino", "Comandante", "C40 MK4",
                "[DEMO] Comandante C40 MK4", "Clics 1–40 (eje estándar)", "Muelas Nitro Blade",
                true, now, now
        ));
        equipmentRepository.create(new Equipment(
                Ids.newId(), userId, "dripper", "Hario", "V60 02",
                "[DEMO] Hario V60 02 Cerámica", "Filtros cónicos 02", "Método de filtrado por goteo",
                true, now, now
        ));
        equipmentRepository.create(new Equipment(
                Ids.newId(), userId, "balanza", "Acaia", "Pearl",
                "[DEMO] Balanza de precisión 0,1 g", "Resolución 0,1 g + cronómetro", null,
                true, now, now
        ));

        waterProfileRepository.create(new WaterProfile(
                Ids.newId(), userId, "[DEMO] Agua Filtrada Laboratorio", "Ósmosis + remineralización",
                Double.valueOf(85.0), Double.valueOf(52.0), null, "Mg 12 mg/L, Ca 18 mg/L",
                today.minusDays(5), "Alcalinidad no medida (se conserva como —).", true, now, now
        ));
    }
}
