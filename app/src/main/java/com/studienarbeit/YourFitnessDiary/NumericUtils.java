package com.studienarbeit.YourFitnessDiary;

public final class NumericUtils {
    private NumericUtils() {
    }

    public static double parseDoubleSafe(String value, double fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            double parsed = Double.parseDouble(value.trim().replace(',', '.'));
            return Double.isFinite(parsed) ? parsed : fallback;
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}
