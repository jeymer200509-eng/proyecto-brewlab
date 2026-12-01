package com.brewlab.domain.format;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formato de valores para la interfaz. Un valor desconocido ({@code null}) se muestra como
 * {@link #UNKNOWN}, nunca como 0.
 */
public final class Formats {

    public static final String UNKNOWN = "—";
    public static final Locale LOCALE = new Locale("es", "CO");

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", LOCALE);
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", LOCALE);

    private Formats() {
    }

    public static String number(Number value, int maxDecimals) {
        if (value == null) {
            return UNKNOWN;
        }
        double d = value.doubleValue();
        if (Double.isNaN(d) || Double.isInfinite(d)) {
            return UNKNOWN;
        }
        StringBuilder pattern = new StringBuilder("#,##0");
        if (maxDecimals > 0) {
            pattern.append('.');
            for (int i = 0; i < maxDecimals; i++) {
                pattern.append('#');
            }
        }
        DecimalFormat df = new DecimalFormat(pattern.toString(), DecimalFormatSymbols.getInstance(LOCALE));
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df.format(BigDecimal.valueOf(d));
    }

    public static String withUnit(Number value, int maxDecimals, String unit) {
        if (value == null) {
            return UNKNOWN;
        }
        String n = number(value, maxDecimals);
        return UNKNOWN.equals(n) ? UNKNOWN : n + "\u00a0" + unit;
    }

    public static String dateTime(Instant instant, ZoneId zone) {
        return instant == null ? UNKNOWN : DATE_TIME.format(instant.atZone(zone));
    }

    public static String date(LocalDate date) {
        return date == null ? UNKNOWN : DATE.format(date);
    }

    public static String text(String value) {
        return value == null || value.trim().isEmpty() ? UNKNOWN : value;
    }

    public static String duration(Integer totalSeconds) {
        if (totalSeconds == null || totalSeconds < 0) {
            return UNKNOWN;
        }
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;
        return mins + ":" + (secs < 10 ? "0" + secs : String.valueOf(secs));
    }
}
