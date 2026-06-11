package com.fintrack.util;

import java.text.NumberFormat;
import java.text.ParseException;
import java.util.Locale;

public final class CurrencyUtil {
    private static final NumberFormat FORMAT = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));

    private CurrencyUtil() {
    }

    public static String format(double value) {
        return FORMAT.format(value);
    }

    public static double parse(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Nominal tidak boleh kosong.");
        }
        String normalized = text.trim()
                .replace("Rp", "")
                .replace("rp", "")
                .replace(" ", "")
                .replace(".", "")
                .replace(",", ".");
        try {
            return Double.parseDouble(normalized);
        } catch (NumberFormatException ex) {
            try {
                return FORMAT.parse(text).doubleValue();
            } catch (ParseException ignored) {
                throw new IllegalArgumentException("Format nominal tidak valid.");
            }
        }
    }
}
