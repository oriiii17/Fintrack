package com.fintrack.util;

import javafx.scene.Parent;
import javafx.scene.Scene;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Logger;

public final class ThemeManager {
    private static final Logger LOG = Logger.getLogger(ThemeManager.class.getName());
    private static final Set<String> SUPPORTED = Set.of("light", "aurora", "dark");
    private static String currentTheme = "light";

    private ThemeManager() {
    }

    public static String currentTheme() {
        return currentTheme;
    }

    public static String normalize(String theme) {
        String value = theme == null ? "light" : theme.trim().toLowerCase(Locale.ROOT);
        return SUPPORTED.contains(value) ? value : "light";
    }

    public static void loadTheme(String theme) {
        currentTheme = normalize(theme);
        LOG.info(() -> "THEME_LOAD normalized=" + currentTheme + " raw=" + theme);
    }

    public static void applyTheme(Parent root) {
        if (root == null) {
            return;
        }
        String appCss = Objects.requireNonNull(
                ThemeManager.class.getResource("/com/fintrack/css/app.css"),
                "CSS /com/fintrack/css/app.css tidak ditemukan."
        ).toExternalForm();
        if (!root.getStylesheets().contains(appCss)) {
            root.getStylesheets().add(appCss);
        }
        root.getStyleClass().removeIf(style -> style.startsWith("theme-"));
        root.getStyleClass().add("theme-" + currentTheme);
        root.applyCss();
        root.requestLayout();
        LOG.info(() -> "THEME_APPLY root normalized=" + currentTheme + " classes=" + root.getStyleClass());
    }

    public static void applyTheme(Scene scene) {
        if (scene == null || scene.getRoot() == null) {
            return;
        }
        String appCss = Objects.requireNonNull(
                ThemeManager.class.getResource("/com/fintrack/css/app.css"),
                "CSS /com/fintrack/css/app.css tidak ditemukan."
        ).toExternalForm();
        if (!scene.getStylesheets().contains(appCss)) {
            scene.getStylesheets().add(appCss);
        }
        Parent root = scene.getRoot();
        root.getStyleClass().removeIf(style -> style.startsWith("theme-"));
        root.getStyleClass().add("theme-" + currentTheme);
        root.applyCss();
        root.requestLayout();
        LOG.info(() -> "THEME_APPLY scene normalized=" + currentTheme + " classes=" + root.getStyleClass());
    }
}
