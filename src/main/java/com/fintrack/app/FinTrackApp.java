package com.fintrack.app;

import com.fintrack.config.DatabaseDiagnostics;
import com.fintrack.config.DatabaseInitializer;
import com.fintrack.util.DialogUtil;
import com.fintrack.util.ThemeManager;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

public class FinTrackApp extends Application {
    @Override
    public void start(Stage stage) {
        SceneManager.setStage(stage);
        ThemeManager.loadTheme("light");
        stage.setTitle("FinTrack - Personal Finance Manager");
        stage.setMinWidth(1180);
        stage.setMinHeight(760);
        stage.setWidth(1440);
        stage.setHeight(920);

        try {
            DatabaseInitializer.initialize();
            DatabaseDiagnostics.logStartupInfo();
        } catch (RuntimeException e) {
            DialogUtil.error(
                    "Koneksi Database Gagal",
                    e.getMessage() + "\n\nPeriksa MySQL/XAMPP, port, user, password, environment variable FINTRACK_DB_*, dan file fintrack-db.properties."
            );
            Platform.exit();
            return;
        }

        SceneManager.showLogin();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
