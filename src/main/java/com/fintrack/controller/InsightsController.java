package com.fintrack.controller;

import com.fintrack.model.entity.Insight;
import com.fintrack.model.service.InsightService;
import com.fintrack.model.service.SessionService;
import com.fintrack.util.DialogUtil;
import com.fintrack.util.AppEvents;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class InsightsController implements Refreshable {
    @FXML private VBox insightsContainer;
    @FXML private Button generateButton;

    private final InsightService insightService = new InsightService();
    private Runnable unsubscribe;

    @FXML
    private void initialize() {
        loadInsights();
        unsubscribe = AppEvents.subscribe(event -> {
            if (event.userId() == SessionService.getCurrentUserId()
                    && (event.type() == AppEvents.Type.TRANSACTION_CHANGED
                    || event.type() == AppEvents.Type.BUDGET_CHANGED
                    || event.type() == AppEvents.Type.CATEGORY_CHANGED)) {
                insightService.generateAndSave();
                loadInsights();
            }
        });
        insightsContainer.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null && unsubscribe != null) {
                unsubscribe.run();
                unsubscribe = null;
            }
        });
    }

    @Override
    public void refresh() {
        loadInsights();
    }

    @FXML
    private void generateInsights() {
        try {
            insightService.generateAndSave();
            loadInsights();
        } catch (RuntimeException e) {
            DialogUtil.error("Insight gagal dibuat", e.getMessage());
        }
    }

    private void loadInsights() {
        insightsContainer.getChildren().clear();
        var insights = insightService.getCurrentUserInsights();
        if (insights.isEmpty()) {
            Label empty = new Label("Belum ada insight. Klik Generate Insight untuk membuat analisis dari data terbaru.");
            empty.getStyleClass().add("muted-label");
            insightsContainer.getChildren().add(empty);
            return;
        }
        for (Insight insight : insights) {
            insightsContainer.getChildren().add(card(insight));
        }
    }

    private VBox card(Insight insight) {
        Label title = new Label(insight.getJudul());
        title.getStyleClass().add("card-title");
        Label desc = new Label(insight.getDeskripsi());
        desc.setWrapText(true);
        desc.getStyleClass().add("muted-label");
        Label pill = new Label(insight.getKategoriInsight() + " | " + insight.getPrioritas());
        pill.getStyleClass().add("metric-chip");
        Button delete = new Button("Hapus");
        delete.getStyleClass().add("danger-button");
        delete.setOnAction(e -> {
            if (DialogUtil.confirm("Hapus insight", "Insight ini akan dihapus. Lanjutkan?")) {
                insightService.delete(insight);
                loadInsights();
            }
        });
        HBox meta = new HBox(8, pill, delete);
        VBox box = new VBox(8, title, desc, meta);
        box.getStyleClass().add("soft-card");
        return box;
    }
}
