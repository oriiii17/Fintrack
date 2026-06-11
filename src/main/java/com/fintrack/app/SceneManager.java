package com.fintrack.app;

import com.fintrack.util.ThemeManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;

public final class SceneManager {
    private static Stage primaryStage;

    private SceneManager() {
    }

    public static void setStage(Stage stage) {
        primaryStage = stage;
    }

    public static Stage getStage() {
        return primaryStage;
    }

    public static void showLogin() {
        // Login/register harus kembali ke tampilan auth default.
        // Jangan membawa theme dark dari sesi user sebelumnya.
        ThemeManager.loadTheme("light");
        showScene("/com/fintrack/fxml/login.fxml", false);
    }

    public static void showRegister() {
        ThemeManager.loadTheme("light");
        showScene("/com/fintrack/fxml/register.fxml", false);
    }

    public static void showMainApp() {
        showScene("/com/fintrack/fxml/main-layout.fxml", true);
    }

    private static void showScene(String fxmlPath, boolean applyAppTheme) {
        if (primaryStage == null) {
            throw new IllegalStateException("Primary stage belum diset.");
        }
        try {
            Parent root = FXMLLoader.load(Objects.requireNonNull(SceneManager.class.getResource(fxmlPath)));
            Scene scene = new Scene(root);
            if (applyAppTheme) {
                ThemeManager.applyTheme(scene);
            }
            primaryStage.setScene(scene);
        } catch (IOException e) {
            throw new RuntimeException("Gagal memuat scene: " + fxmlPath, e);
        }
    }
}
