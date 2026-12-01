package com.brewlab.domain.analytics;

import com.brewlab.domain.model.BrewSession;
import com.brewlab.domain.model.SensoryAssessment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Motor determinista y explicable basado en reglas para proponer hipótesis de siguiente prueba.
 * Toda sugerencia se etiqueta explícitamente como hipótesis orientativa, jamás como causa probada.
 */
public final class RuleRecommendationEngine {

    public static final class RuleSuggestion {
        private final String ruleCode;
        private final String title;
        private final String targetVariable;
        private final String observation;
        private final String suggestedHypothesis;
        private final String suggestedNextAction;

        public RuleSuggestion(String ruleCode, String title, String targetVariable,
                              String observation, String suggestedHypothesis, String suggestedNextAction) {
            this.ruleCode = ruleCode;
            this.title = title;
            this.targetVariable = targetVariable;
            this.observation = observation;
            this.suggestedHypothesis = suggestedHypothesis;
            this.suggestedNextAction = suggestedNextAction;
        }

        public String getRuleCode() { return ruleCode; }
        public String getTitle() { return title; }
        public String getTargetVariable() { return targetVariable; }
        public String getObservation() { return observation; }
        public String getSuggestedHypothesis() { return suggestedHypothesis; }
        public String getSuggestedNextAction() { return suggestedNextAction; }
    }

    private RuleRecommendationEngine() {
    }

    public static List<RuleSuggestion> evaluate(BrewSession session, SensoryAssessment assessment) {
        if (session == null) {
            return Collections.emptyList();
        }
        List<RuleSuggestion> suggestions = new ArrayList<>();

        Integer totalS = session.getTotalTimeSeconds();
        Integer minS = session.getPlannedTargetTimeMinS();
        Integer maxS = session.getPlannedTargetTimeMaxS();

        double scaleMax = assessment != null ? assessment.getScaleMax() : 5.0;
        double highThreshold = scaleMax * 0.72;
        double lowThreshold = scaleMax * 0.45;

        boolean timeOverMax = totalS != null && maxS != null && totalS.intValue() > maxS.intValue() + 10;
        boolean highBitterness = assessment != null && assessment.getBitterness() != null
                && assessment.getBitterness().doubleValue() >= highThreshold;

        if (timeOverMax && highBitterness) {
            suggestions.add(new RuleSuggestion(
                    "R-01",
                    "Hipótesis de drenaje lento y amargor elevado",
                    "Molienda",
                    "Tiempo total (" + totalS + " s) superior al objetivo (" + maxS + " s) con amargor alto ("
                            + assessment.getBitternessDisplay() + " / " + assessment.getAttributeScale() + ").",
                    "Hipótesis orientativa: una molienda ligeramente más gruesa reduciría la resistencia hidráulica y atenuaría compuestos amargos tardíos.",
                    "Mantén fijos dosis, agua y temperatura; abre la molienda 1 a 2 pasos en el siguiente ensayo."
            ));
        } else if (timeOverMax) {
            suggestions.add(new RuleSuggestion(
                    "R-02",
                    "Hipótesis de tiempo de contacto prolongado",
                    "Molienda o caudal de vertido",
                    "Tiempo medido (" + totalS + " s) por encima del rango previsto (" + maxS + " s).",
                    "Hipótesis orientativa: si percibes astringencia en el posgusto, engrosar un paso la molienda acercará el drenaje al rango objetivo.",
                    "Repite la receta modificando solo el ajuste de molienda (+1 o +2 pasos)."
            ));
        }

        boolean timeUnderMin = totalS != null && minS != null && totalS.intValue() < minS.intValue() - 10;
        boolean highAcidity = assessment != null && assessment.getAcidity() != null
                && assessment.getAcidity().doubleValue() >= highThreshold;
        boolean lowSweetness = assessment != null && assessment.getSweetness() != null
                && assessment.getSweetness().doubleValue() <= lowThreshold;

        if (timeUnderMin || (highAcidity && lowSweetness)) {
            suggestions.add(new RuleSuggestion(
                    "R-03",
                    "Hipótesis de contacto corto o extracción incompleta de dulzor",
                    "Molienda o Temperatura (°C)",
                    (timeUnderMin ? "Tiempo medido (" + totalS + " s) inferior al mínimo objetivo (" + minS + " s). " : "")
                            + (highAcidity && lowSweetness ? "Acidez alta acompañada de dulzor bajo." : ""),
                    "Hipótesis orientativa: afinar ligeramente la molienda o subir 1,5 °C la temperatura podría aumentar el dulzor percibido.",
                    "Modifica solo una variable: afina 1 a 2 pasos la molienda manteniendo ratio y temperatura."
            ));
        }

        if (session.getPlannedWaterG() != null && session.getActualWaterG() != null) {
            double diffWater = Math.abs(session.getActualWaterG().doubleValue() - session.getPlannedWaterG().doubleValue());
            if (diffWater >= 8.0) {
                suggestions.add(new RuleSuggestion(
                        "R-04",
                        "Control de repetibilidad en peso de agua vertida",
                        "Control de vertido (g)",
                        "El agua real (" + session.getActualWaterDisplay()
                                + ") difiere ≥ 8 g del agua prevista (" + session.getPlannedWaterDisplay() + ").",
                        "Hipótesis orientativa: estabilizar el peso final de agua permitirá aislar el efecto de otras variables sin variación de dilución.",
                        "Repite la receta verificando el corte de vertido en balanza antes de ajustar otras variables."
                ));
            }
        }

        if (suggestions.isEmpty()) {
            suggestions.add(new RuleSuggestion(
                    "R-00",
                    "Sesión dentro de rango — Exploración controlada de una variable",
                    "Una variable a elección",
                    "Los valores medidos se mantuvieron cercanos a la receta prevista.",
                    "Hipótesis orientativa: para comparar mejoras con rigor, varía solo una variable principal (p. ej. ±1,5 °C o ±2 pasos de molienda) en la siguiente preparación del mismo café.",
                    "Duplica la receta, ajusta una sola variable y compara ambas sesiones en Analítica."
            ));
        }
        return Collections.unmodifiableList(suggestions);
    }
}
