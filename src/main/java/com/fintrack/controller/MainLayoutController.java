package com.fintrack.controller;

import com.fintrack.app.SceneManager;
import com.fintrack.model.entity.User;
import com.fintrack.model.service.NavigationHistoryService;
import com.fintrack.model.service.SessionService;
import com.fintrack.util.AppEvents;
import com.fintrack.util.DialogUtil;
import com.fintrack.util.ProfileImageUtil;
import com.fintrack.util.ThemeManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class MainLayoutController {
    @FXML private BorderPane rootPane;
    @FXML private Button dashboardButton;
    @FXML private Button transactionsButton;
    @FXML private Button budgetsButton;
    @FXML private Button goalsButton;
    @FXML private Button insightsButton;
    @FXML private Button reportsButton;
    @FXML private Button settingsButton;
    @FXML private Label profileInitialsLabel;
    @FXML private Label profileNameLabel;
    @FXML private ImageView profileImageView;

    private final Map<String, Node> pageCache = new HashMap<>();
    private final Map<String, Object> controllerCache = new HashMap<>();
    private Runnable unsubscribe;

    @FXML
    private void initialize() {
        refreshProfile();
        ThemeManager.loadTheme(SessionService.getCurrentUser().getTema());
        ThemeManager.applyTheme(rootPane);
        showDashboard();

        unsubscribe = AppEvents.subscribe(event -> {
            if (event.userId() == SessionService.getCurrentUserId()) {
                if (event.type() == AppEvents.Type.PROFILE_CHANGED) {
                    refreshProfile();
                } else if (event.type() == AppEvents.Type.THEME_CHANGED) {
                    if (rootPane.getScene() != null) {
                        ThemeManager.applyTheme(rootPane.getScene());
                    } else {
                        ThemeManager.applyTheme(rootPane);
                    }
                }
            }
        });

        rootPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null && unsubscribe != null) {
                unsubscribe.run();
                unsubscribe = null;
            }
        });

    }

    private void refreshProfile() {
        User user = SessionService.getCurrentUser();
        profileInitialsLabel.setText(user.getInitials());
        profileNameLabel.setText(user.getNama());
        refreshProfileImage(user);
    }

    private void refreshProfileImage(User user) {
        boolean hasImage = ProfileImageUtil.applyCircularImage(profileImageView, user.getFotoProfil(), 50);
        profileImageView.setVisible(hasImage);
        profileImageView.setManaged(hasImage);
        profileInitialsLabel.setVisible(!hasImage);
        profileInitialsLabel.setManaged(!hasImage);
    }

    @FXML private void showDashboard() { loadCached("/com/fintrack/fxml/dashboard-view.fxml", "dashboard", dashboardButton, true); }
    @FXML private void showTransactions() { loadCached("/com/fintrack/fxml/transactions-view.fxml", "transactions", transactionsButton, true); }
    @FXML private void showBudgets() { loadCached("/com/fintrack/fxml/budgets-view.fxml", "budgets", budgetsButton, true); }
    @FXML private void showGoals() { loadCached("/com/fintrack/fxml/goals-view.fxml", "goals", goalsButton, true); }
    @FXML private void showInsights() { loadCached("/com/fintrack/fxml/insights-view.fxml", "insights", insightsButton, true); }
    @FXML private void showReports() { loadCached("/com/fintrack/fxml/reports-view.fxml", "reports", reportsButton, true); }
    @FXML private void showSettings() { loadCached("/com/fintrack/fxml/settings-view.fxml", "settings", settingsButton, true); }

    @FXML
    private void goBack() {
        String page = NavigationHistoryService.back();
        if (page == null) return;
        switch (page) {
            case "dashboard" -> loadCached("/com/fintrack/fxml/dashboard-view.fxml", "dashboard", dashboardButton, false);
            case "transactions" -> loadCached("/com/fintrack/fxml/transactions-view.fxml", "transactions", transactionsButton, false);
            case "budgets" -> loadCached("/com/fintrack/fxml/budgets-view.fxml", "budgets", budgetsButton, false);
            case "goals" -> loadCached("/com/fintrack/fxml/goals-view.fxml", "goals", goalsButton, false);
            case "insights" -> loadCached("/com/fintrack/fxml/insights-view.fxml", "insights", insightsButton, false);
            case "reports" -> loadCached("/com/fintrack/fxml/reports-view.fxml", "reports", reportsButton, false);
            case "settings" -> loadCached("/com/fintrack/fxml/settings-view.fxml", "settings", settingsButton, false);
            default -> loadCached("/com/fintrack/fxml/dashboard-view.fxml", "dashboard", dashboardButton, false);
        }
    }

    private void loadCached(String fxml, String page, Button activeButton, boolean pushHistory) {
        try {
            Node node = pageCache.get(fxml);
            if (node == null) {
                FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(getClass().getResource(fxml)));
                node = loader.load();
                pageCache.put(fxml, node);
                controllerCache.put(fxml, loader.getController());
            }

            rootPane.setCenter(node);
            if (pushHistory) {
                NavigationHistoryService.push(page);
            }
            setActive(activeButton);

            if (rootPane.getScene() != null) {
                ThemeManager.applyTheme(rootPane.getScene());
            } else {
                ThemeManager.applyTheme(rootPane);
            }

            refreshCachedController(fxml);
        } catch (IOException | RuntimeException e) {
            DialogUtil.error("Gagal membuka halaman", e.getMessage());
        }
    }

    private void refreshCachedController(String fxml) {
        Object controller = controllerCache.get(fxml);
        if (controller instanceof Refreshable refreshable) {
            refreshable.refresh();
        }
    }

    @FXML
    private void logout() {
        if (DialogUtil.confirm("Keluar", "Keluar dari akun saat ini?")) {
            pageCache.clear();
            controllerCache.clear();
            NavigationHistoryService.clear();
            SessionService.clear();
            ThemeManager.loadTheme("light");
            SceneManager.showLogin();
        }
    }

    private void setActive(Button active) {
        List<Button> buttons = List.of(dashboardButton, transactionsButton, budgetsButton, goalsButton, insightsButton, reportsButton, settingsButton);
        for (Button button : buttons) {
            button.getStyleClass().remove("nav-button-active");
        }
        if (!active.getStyleClass().contains("nav-button-active")) {
            active.getStyleClass().add("nav-button-active");
        }
    }
}
