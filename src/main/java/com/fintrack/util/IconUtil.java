package com.fintrack.util;

public final class IconUtil {
    private IconUtil() {
    }

    public static String defaultIcon(String iconKey) {
        if (iconKey == null || iconKey.isBlank()) return "savings";
        return iconKey.trim().toLowerCase();
    }

    public static String defaultColor(String color) {
        if (color == null || color.isBlank()) return "#4F7CFF";
        return color.trim();
    }
}
