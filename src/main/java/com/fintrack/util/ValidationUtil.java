package com.fintrack.util;

public final class ValidationUtil {
    private ValidationUtil() {
    }

    public static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    public static boolean isPin(String pin) {
        return pin != null && pin.matches("\\d{4}");
    }

    public static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
