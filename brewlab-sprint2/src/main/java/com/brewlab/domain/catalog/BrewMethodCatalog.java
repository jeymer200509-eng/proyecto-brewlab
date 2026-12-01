package com.brewlab.domain.catalog;

import com.brewlab.domain.Ids;
import com.brewlab.domain.calc.BrewRatio;
import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.RecipeStep;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Catálogo de métodos de preparación disponibles y sus parámetros base editables (HU-09).
 * <p>
 * Los valores base son puntos de partida ilustrativos y editables; jamás se presentan como
 * una receta universal ni sustituyen las mediciones reales del usuario.
 */
public final class BrewMethodCatalog {

    public static final class MethodPreset {
        private final String code;
        private final String name;
        private final String category;
        private final String description;
        private final double baseDoseG;
        private final double baseWaterG;
        private final double baseTempC;
        private final String grindGuide;
        private final int targetTimeMinS;
        private final int targetTimeMaxS;
        private final List<StepTemplate> defaultSteps;

        public MethodPreset(String code, String name, String category, String description,
                            double baseDoseG, double baseWaterG, double baseTempC,
                            String grindGuide, int targetTimeMinS, int targetTimeMaxS,
                            List<StepTemplate> defaultSteps) {
            this.code = code;
            this.name = name;
            this.category = category;
            this.description = description;
            this.baseDoseG = baseDoseG;
            this.baseWaterG = baseWaterG;
            this.baseTempC = baseTempC;
            this.grindGuide = grindGuide;
            this.targetTimeMinS = targetTimeMinS;
            this.targetTimeMaxS = targetTimeMaxS;
            this.defaultSteps = Collections.unmodifiableList(new ArrayList<>(defaultSteps));
        }

        public String getCode() { return code; }
        public String getName() { return name; }
        public String getCategory() { return category; }
        public String getDescription() { return description; }
        public double getBaseDoseG() { return baseDoseG; }
        public double getBaseWaterG() { return baseWaterG; }
        public double getBaseTempC() { return baseTempC; }
        public String getGrindGuide() { return grindGuide; }
        public int getTargetTimeMinS() { return targetTimeMinS; }
        public int getTargetTimeMaxS() { return targetTimeMaxS; }
        public List<StepTemplate> getDefaultSteps() { return defaultSteps; }

        public String getRatioDisplay() {
            String fmt = BrewRatio.of(Double.valueOf(baseWaterG), Double.valueOf(baseDoseG)).format(Formats.LOCALE);
            return fmt != null ? fmt : Formats.UNKNOWN;
        }

        public String getDoseDisplay() {
            return Formats.withUnit(Double.valueOf(baseDoseG), 1, "g");
        }

        public String getWaterDisplay() {
            return Formats.withUnit(Double.valueOf(baseWaterG), 0, "g");
        }

        public String getTempDisplay() {
            return Formats.withUnit(Double.valueOf(baseTempC), 1, "°C");
        }

        public String getTargetTimeDisplay() {
            if (targetTimeMinS == targetTimeMaxS) {
                return Formats.duration(Integer.valueOf(targetTimeMinS));
            }
            return Formats.duration(Integer.valueOf(targetTimeMinS)) + "–" + Formats.duration(Integer.valueOf(targetTimeMaxS));
        }

        public List<RecipeStep> instantiateSteps(String recipeId) {
            List<RecipeStep> list = new ArrayList<>(defaultSteps.size());
            int order = 1;
            for (StepTemplate st : defaultSteps) {
                list.add(new RecipeStep(
                        Ids.newId(), recipeId, order++,
                        st.title, st.instruction,
                        st.startSeconds, st.durationSeconds,
                        st.waterDoseG, st.cumulativeWaterG, st.toleranceSeconds
                ));
            }
            return list;
        }
    }

    public static final class StepTemplate {
        final String title;
        final String instruction;
        final int startSeconds;
        final Integer durationSeconds;
        final Double waterDoseG;
        final Double cumulativeWaterG;
        final Integer toleranceSeconds;

        public StepTemplate(String title, String instruction, int startSeconds,
                            Integer durationSeconds, Double waterDoseG,
                            Double cumulativeWaterG, Integer toleranceSeconds) {
            this.title = title;
            this.instruction = instruction;
            this.startSeconds = startSeconds;
            this.durationSeconds = durationSeconds;
            this.waterDoseG = waterDoseG;
            this.cumulativeWaterG = cumulativeWaterG;
            this.toleranceSeconds = toleranceSeconds;
        }
    }

    private static final List<MethodPreset> PRESETS;

    static {
        List<MethodPreset> list = new ArrayList<>();

        list.add(new MethodPreset(
                "v60", "V60", "Percolación cónica",
                "Filtro cónico de flujo rápido; resalta claridad aromática y acidez definida.",
                15.0, 250.0, 93.0, "Media-fina (ej. 22–26 clics Comandante)", 165, 195,
                List.of(
                        new StepTemplate("Preinfusión", "Verter en espiral desde el centro para saturar toda la cama.", 0, 45, 45.0, 45.0, 5),
                        new StepTemplate("Primer vertido principal", "Mantener flujo constante en círculos concéntricos hasta 150 g.", 45, 45, 105.0, 150.0, 5),
                        new StepTemplate("Segundo vertido", "Verter suavemente al centro hasta completar 250 g acumulados.", 90, 45, 100.0, 250.0, 5),
                        new StepTemplate("Drenaje final", "Esperar drenaje completo de la cama y registrar tiempo total.", 135, 45, 0.0, 250.0, 15)
                )
        ));

        list.add(new MethodPreset(
                "kalita", "Kalita Wave", "Percolación fondo plano",
                "Base plana con tres orificios que favorece extracción homogénea y dulzor balanceado.",
                16.0, 260.0, 92.0, "Media (ej. 24–28 clics Comandante)", 170, 200,
                List.of(
                        new StepTemplate("Preinfusión", "Humedecer de manera uniforme la cama plana.", 0, 40, 48.0, 48.0, 5),
                        new StepTemplate("Pulso 1", "Verter en círculos suaves evitando paredes del filtro.", 40, 40, 102.0, 150.0, 5),
                        new StepTemplate("Pulso 2", "Completar nivel hasta 260 g manteniendo altura constante.", 80, 45, 110.0, 260.0, 5),
                        new StepTemplate("Drenaje", "Permitir drenaje estable y registrar tiempo real.", 125, 55, 0.0, 260.0, 15)
                )
        ));

        list.add(new MethodPreset(
                "chemex", "Chemex", "Percolación filtro grueso",
                "Filtro de papel grueso que retiene aceites y aporta una taza limpia y sedosa.",
                24.0, 400.0, 93.0, "Media-gruesa (ej. 27–31 clics Comandante)", 210, 255,
                List.of(
                        new StepTemplate("Preinfusión", "Saturar café molido y dejar desgasificar.", 0, 45, 60.0, 60.0, 5),
                        new StepTemplate("Vertido central 1", "Verter en espiral lenta hasta 230 g acumulados.", 45, 55, 170.0, 230.0, 10),
                        new StepTemplate("Vertido central 2", "Completar hasta 400 g sin sobrepasar el borde del cono.", 100, 55, 170.0, 400.0, 10),
                        new StepTemplate("Drenaje final", "Esperar drenaje completo y retirar el filtro.", 155, 75, 0.0, 400.0, 15)
                )
        ));

        list.add(new MethodPreset(
                "aeropress", "AeroPress", "Inmersión + presión",
                "Versátil y reproducible; combina inmersión controlada con filtrado por presión manual.",
                14.0, 210.0, 90.0, "Media-fina (ej. 18–22 clics Comandante)", 105, 135,
                List.of(
                        new StepTemplate("Vertido total", "Añadir 210 g de agua sobre la cama de café.", 0, 20, 210.0, 210.0, 5),
                        new StepTemplate("Agitación e inmersión", "Revolver 3 veces suavemente e insertar el émbolo para crear sello.", 20, 70, 0.0, 210.0, 5),
                        new StepTemplate("Prensado lento", "Presionar con fuerza constante durante ~30 s hasta el silbido.", 90, 30, 0.0, 210.0, 10)
                )
        ));

        list.add(new MethodPreset(
                "prensa", "Prensa Francesa", "Inmersión total",
                "Filtro metálico que conserva aceites y aporta cuerpo pronunciado y textura envolvente.",
                18.0, 270.0, 94.0, "Gruesa (ej. 30–34 clics Comandante)", 240, 270,
                List.of(
                        new StepTemplate("Inmersión inicial", "Verter todo el agua mojando completamente el café molido.", 0, 30, 270.0, 270.0, 5),
                        new StepTemplate("Reposo y ruptura de costra", "A los 4:00 romper la costra suavemente y retirar espuma.", 240, 20, 0.0, 270.0, 10),
                        new StepTemplate("Decantación y servicio", "Bajar el émbolo hasta la superficie y servir sin agitar.", 260, 15, 0.0, 270.0, 10)
                )
        ));

        list.add(new MethodPreset(
                "origami", "Origami", "Percolación acanalada",
                "Geometría con 20 canales que acelera la evacuación y acepta filtros cónicos o planos.",
                15.0, 240.0, 92.5, "Media-fina (ej. 22–25 clics Comandante)", 150, 180,
                List.of(
                        new StepTemplate("Preinfusión", "Saturar la cama con 45 g de agua.", 0, 40, 45.0, 45.0, 5),
                        new StepTemplate("Primer vertido", "Verter en espiral hasta 145 g acumulados.", 40, 40, 100.0, 145.0, 5),
                        new StepTemplate("Segundo vertido", "Completar hasta 240 g acumulados.", 80, 40, 95.0, 240.0, 5),
                        new StepTemplate("Drenaje", "Esperar drenaje completo y anotar tiempo real.", 120, 45, 0.0, 240.0, 10)
                )
        ));

        list.add(new MethodPreset(
                "clever", "Clever Dripper", "Inmersión + drenaje",
                "Inmersión con válvula de drenaje por filtro de papel; alta repetibilidad y limpieza.",
                16.0, 256.0, 93.0, "Media (ej. 24–27 clics Comandante)", 180, 210,
                List.of(
                        new StepTemplate("Inmersión", "Verter 256 g de agua y revolver ligeramente para humedecer.", 0, 120, 256.0, 256.0, 10),
                        new StepTemplate("Apertura de válvula", "Colocar el dripper sobre la jarra para iniciar el drenaje.", 120, 75, 0.0, 256.0, 15)
                )
        ));

        PRESETS = Collections.unmodifiableList(list);
    }

    private BrewMethodCatalog() {
    }

    public static List<MethodPreset> all() {
        return PRESETS;
    }

    public static MethodPreset findByCode(String code) {
        if (code == null) {
            return null;
        }
        String normalized = code.trim().toLowerCase();
        for (MethodPreset preset : PRESETS) {
            if (preset.getCode().equals(normalized) || preset.getName().equalsIgnoreCase(code.trim())) {
                return preset;
            }
        }
        return null;
    }
}
