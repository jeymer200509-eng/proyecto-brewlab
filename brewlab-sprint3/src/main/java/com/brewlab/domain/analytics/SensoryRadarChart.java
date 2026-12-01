package com.brewlab.domain.analytics;

import com.brewlab.domain.format.Formats;
import com.brewlab.domain.model.SensoryAssessment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Generador determinista de gráficos de perfil sensorial SVG propios (HU-17).
 * <p>
 * Principio de honestidad de datos: jamás dibuja valores {@code null} como {@code 0}.
 * Si una evaluación tiene menos de 3 atributos medidos o escalas incompatibles entre sesiones,
 * deshabilita el polígono radar y deja disponible la vista de barras y tabla subyacente.
 */
public final class SensoryRadarChart {

    public static final String[] AXIS_LABELS = {
            "Aroma", "Sabor", "Acidez", "Dulzor", "Amargor", "Cuerpo", "Posgusto", "Balance"
    };

    public static final class AxisPoint {
        private final String label;
        private final double endX;
        private final double endY;
        private final double labelX;
        private final double labelY;

        public AxisPoint(String label, double endX, double endY, double labelX, double labelY) {
            this.label = label;
            this.endX = endX;
            this.endY = endY;
            this.labelX = labelX;
            this.labelY = labelY;
        }

        public String getLabel() { return label; }
        public double getEndX() { return endX; }
        public double getEndY() { return endY; }
        public double getLabelX() { return labelX; }
        public double getLabelY() { return labelY; }
    }

    public static final class DataPoint {
        private final String axisLabel;
        private final Double value;
        private final double x;
        private final double y;
        private final int barPercent;

        public DataPoint(String axisLabel, Double value, double x, double y, int barPercent) {
            this.axisLabel = axisLabel;
            this.value = value;
            this.x = x;
            this.y = y;
            this.barPercent = barPercent;
        }

        public String getAxisLabel() { return axisLabel; }
        public Double getValue() { return value; }
        public String getValueDisplay() { return value == null ? Formats.UNKNOWN : Formats.number(value, 1); }
        public double getX() { return x; }
        public double getY() { return y; }
        public int getBarPercent() { return barPercent; }
        public boolean isPresent() { return value != null; }
    }

    public static final class Series {
        private final String label;
        private final String colorHex;
        private final String polygonPoints;
        private final List<DataPoint> points;
        private final boolean completeForPolygon;
        private final int evaluatedCount;

        public Series(String label, String colorHex, String polygonPoints,
                      List<DataPoint> points, boolean completeForPolygon, int evaluatedCount) {
            this.label = label;
            this.colorHex = colorHex;
            this.polygonPoints = polygonPoints;
            this.points = Collections.unmodifiableList(points);
            this.completeForPolygon = completeForPolygon;
            this.evaluatedCount = evaluatedCount;
        }

        public String getLabel() { return label; }
        public String getColorHex() { return colorHex; }
        public String getPolygonPoints() { return polygonPoints; }
        public List<DataPoint> getPoints() { return points; }
        public boolean isCompleteForPolygon() { return completeForPolygon; }
        public int getEvaluatedCount() { return evaluatedCount; }
    }

    private final double scaleMax;
    private final String scaleLabel;
    private final int sampleSize;
    private final boolean radarEligible;
    private final String warningMessage;
    private final List<AxisPoint> axes;
    private final List<String> ringPolygons;
    private final List<Series> series;

    private SensoryRadarChart(double scaleMax, String scaleLabel, int sampleSize,
                              boolean radarEligible, String warningMessage,
                              List<AxisPoint> axes, List<String> ringPolygons, List<Series> series) {
        this.scaleMax = scaleMax;
        this.scaleLabel = scaleLabel;
        this.sampleSize = sampleSize;
        this.radarEligible = radarEligible;
        this.warningMessage = warningMessage;
        this.axes = Collections.unmodifiableList(axes);
        this.ringPolygons = Collections.unmodifiableList(ringPolygons);
        this.series = Collections.unmodifiableList(series);
    }

    public static SensoryRadarChart build(List<String> labels, List<SensoryAssessment> assessments, List<String> colors) {
        double cx = 190.0;
        double cy = 190.0;
        double radius = 128.0;
        int axisCount = AXIS_LABELS.length;

        List<AxisPoint> axes = new ArrayList<>(axisCount);
        for (int i = 0; i < axisCount; i++) {
            double angle = Math.toRadians(-90.0 + (360.0 * i / axisCount));
            double ex = cx + radius * Math.cos(angle);
            double ey = cy + radius * Math.sin(angle);
            double lx = cx + (radius + 24.0) * Math.cos(angle);
            double ly = cy + (radius + 20.0) * Math.sin(angle);
            axes.add(new AxisPoint(AXIS_LABELS[i], ex, ey, lx, ly));
        }

        List<String> rings = new ArrayList<>();
        for (int r = 1; r <= 5; r++) {
            double factor = r / 5.0;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < axisCount; i++) {
                double angle = Math.toRadians(-90.0 + (360.0 * i / axisCount));
                double x = cx + radius * factor * Math.cos(angle);
                double y = cy + radius * factor * Math.sin(angle);
                if (i > 0) sb.append(' ');
                sb.append(String.format(Locale.US, "%.1f,%.1f", x, y));
            }
            rings.add(sb.toString());
        }

        if (assessments == null || assessments.isEmpty()) {
            return new SensoryRadarChart(5.0, "1-5", 0, false,
                    "No hay evaluaciones sensoriales registradas para graficar.", axes, rings, Collections.emptyList());
        }

        String firstScale = null;
        boolean mixedScales = false;
        double scaleMax = 5.0;
        for (SensoryAssessment a : assessments) {
            if (a == null) continue;
            if (firstScale == null) {
                firstScale = a.getAttributeScale();
                scaleMax = a.getScaleMax();
            } else if (!firstScale.equals(a.getAttributeScale())) {
                mixedScales = true;
            }
        }
        if (firstScale == null) {
            return new SensoryRadarChart(5.0, "1-5", 0, false,
                    "Las sesiones seleccionadas aún no tienen evaluaciones sensoriales vinculadas.", axes, rings, Collections.emptyList());
        }

        List<Series> builtSeries = new ArrayList<>();
        int validSeriesCount = 0;
        for (int idx = 0; idx < assessments.size(); idx++) {
            SensoryAssessment a = assessments.get(idx);
            if (a == null) continue;
            Double[] vals = extractValues(a);
            List<DataPoint> pts = new ArrayList<>(axisCount);
            StringBuilder poly = new StringBuilder();
            int nonNull = 0;
            for (int i = 0; i < axisCount; i++) {
                Double v = vals[i];
                if (v != null) {
                    nonNull++;
                    double ratio = Math.max(0.0, Math.min(1.0, v.doubleValue() / scaleMax));
                    double angle = Math.toRadians(-90.0 + (360.0 * i / axisCount));
                    double x = cx + radius * ratio * Math.cos(angle);
                    double y = cy + radius * ratio * Math.sin(angle);
                    if (poly.length() > 0) poly.append(' ');
                    poly.append(String.format(Locale.US, "%.1f,%.1f", x, y));
                    pts.add(new DataPoint(AXIS_LABELS[i], v, x, y, (int) Math.round(ratio * 100.0)));
                } else {
                    pts.add(new DataPoint(AXIS_LABELS[i], null, cx, cy, 0));
                }
            }
            boolean polygonOk = nonNull >= 3 && !mixedScales;
            if (polygonOk) validSeriesCount++;
            String label = (labels != null && idx < labels.size()) ? labels.get(idx) : "Evaluación #" + (idx + 1);
            String color = (colors != null && idx < colors.size()) ? colors.get(idx) : "#edb17c";
            builtSeries.add(new Series(label, color, poly.toString(), pts, polygonOk, nonNull));
        }

        String warning = null;
        if (mixedScales) {
            warning = "Escalas incompatibles entre evaluaciones; el radar se omite para no distorsionar la comparación. Consulta la tabla de valores declarados.";
        } else if (validSeriesCount == 0) {
            warning = "Se requieren al menos 3 atributos evaluados por catación para trazar el perfil radar (los atributos vacíos no se dibujan como 0).";
        }

        return new SensoryRadarChart(scaleMax, firstScale, builtSeries.size(),
                validSeriesCount > 0 && !mixedScales, warning, axes, rings, builtSeries);
    }

    private static Double[] extractValues(SensoryAssessment a) {
        return new Double[] {
                a.getFragranceAroma(),
                a.getFlavor(),
                a.getAcidity(),
                a.getSweetness(),
                a.getBitterness(),
                a.getBodyTexture(),
                a.getAftertaste(),
                a.getBalance()
        };
    }

    public double getScaleMax() { return scaleMax; }
    public String getScaleLabel() { return scaleLabel; }
    public int getSampleSize() { return sampleSize; }
    public boolean isRadarEligible() { return radarEligible; }
    public String getWarningMessage() { return warningMessage; }
    public List<AxisPoint> getAxes() { return axes; }
    public List<String> getRingPolygons() { return ringPolygons; }
    public List<Series> getSeries() { return series; }
}
