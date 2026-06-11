package com.fintrack.controller;

import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;
import com.fintrack.model.entity.TargetKeuangan;
import com.fintrack.model.service.CategoryService;
import com.fintrack.model.service.GoalService;
import com.fintrack.model.service.SessionService;
import com.fintrack.util.CurrencyUtil;
import com.fintrack.util.AppClock;
import com.fintrack.util.DialogUtil;
import com.fintrack.util.AppEvents;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

public class GoalsController implements Refreshable {
    @FXML private TextField titleField;
    @FXML private ComboBox<Kategori> savingCategoryComboBox;
    @FXML private TextField targetField;
    @FXML private TextField savedField;
    @FXML private DatePicker targetDatePicker;
    @FXML private Button saveButton;
    @FXML private Button deleteButton;
    @FXML private FlowPane goalsContainer;

    private final CategoryService categoryService = new CategoryService();
    private final GoalService goalService = new GoalService();
    private Runnable unsubscribe;
    private TargetKeuangan selected;

    @FXML
    private void initialize() {
        refreshSavingCategories();
        savingCategoryComboBox.valueProperty().addListener((obs, old, value) -> updateSavedFieldMode());
        targetDatePicker.setValue(AppClock.today().plusMonths(6));
        loadGoals();
        unsubscribe = AppEvents.subscribe(event -> {
            if (event.userId() == SessionService.getCurrentUserId()
                    && (event.type() == AppEvents.Type.TRANSACTION_CHANGED
                    || event.type() == AppEvents.Type.GOAL_CHANGED
                    || event.type() == AppEvents.Type.CATEGORY_CHANGED)) {
                loadGoals();
            }
        });
        goalsContainer.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null && unsubscribe != null) {
                unsubscribe.run();
                unsubscribe = null;
            }
        });
    }

    @Override
    public void refresh() {
        refreshSavingCategories();
        loadGoals();
    }

    private void refreshSavingCategories() {
        savingCategoryComboBox.setItems(FXCollections.observableArrayList(categoryService.getCurrentUserCategories(JenisTransaksi.PEMASUKAN)));
    }

    @FXML
    private void saveGoal() {
        try {
            double target = CurrencyUtil.parse(targetField.getText());
            double saved = savingCategoryComboBox.getValue() == null
                    ? (savedField.getText() == null || savedField.getText().isBlank() ? 0 : CurrencyUtil.parse(savedField.getText()))
                    : 0;
            goalService.save(selected == null ? null : selected.getId(), titleField.getText(), savingCategoryComboBox.getValue(), target, saved, targetDatePicker.getValue());
            clearForm();
            loadGoals();
        } catch (RuntimeException e) {
            DialogUtil.error("Target gagal disimpan", e.getMessage());
        }
    }

    @FXML
    private void deleteGoal() {
        if (selected == null) {
            DialogUtil.error("Hapus target", "Pilih target terlebih dahulu.");
            return;
        }
        if (DialogUtil.confirm("Hapus target", "Target akan dihapus permanen. Lanjutkan?")) {
            try {
                goalService.delete(selected);
                clearForm();
                loadGoals();
            } catch (RuntimeException e) {
                DialogUtil.error("Target gagal dihapus", e.getMessage());
            }
        }
    }

    @FXML
    private void clearForm() {
        selected = null;
        titleField.clear();
        savingCategoryComboBox.getSelectionModel().clearSelection();
        targetField.clear();
        savedField.clear();
        targetDatePicker.setValue(AppClock.today().plusMonths(6));
        saveButton.setText("Tambah Target");
        deleteButton.setDisable(true);
        updateSavedFieldMode();
    }

    private void updateSavedFieldMode() {
        boolean linkedToIncomeCategory = savingCategoryComboBox.getValue() != null;
        savedField.setDisable(linkedToIncomeCategory);
        savedField.setPromptText(linkedToIncomeCategory
                ? "Otomatis dari pemasukan kategori"
                : "Nominal awal manual");
        if (linkedToIncomeCategory) {
            savedField.clear();
        }
    }

    private void loadGoals() {
        goalsContainer.getChildren().clear();
        var goals = goalService.getCurrentUserGoals();
        if (goals.isEmpty()) {
            Label empty = new Label("Belum ada target keuangan. Tambahkan target tabungan pertama.");
            empty.getStyleClass().add("muted-label");
            goalsContainer.getChildren().add(empty);
            return;
        }
        for (TargetKeuangan goal : goals) {
            goalsContainer.getChildren().add(goalCard(goal));
        }
    }

    private VBox goalCard(TargetKeuangan goal) {
        Label title = new Label(goal.getJudulTarget());
        title.getStyleClass().add("card-title");
        Label amount = new Label(CurrencyUtil.format(goal.getNominalSaatIni()) + " / " + CurrencyUtil.format(goal.getTargetNominal()));
        amount.getStyleClass().add("muted-label");
        Label eta = new Label(goal.estimasiStatus());
        eta.getStyleClass().add("micro-label");
        ProgressBar progress = new ProgressBar(goal.progress());
        progress.setMaxWidth(Double.MAX_VALUE);
        Button edit = new Button("Edit");
        edit.getStyleClass().add("secondary-button");
        edit.setOnAction(e -> populate(goal));
        Button delete = new Button("Hapus");
        delete.getStyleClass().add("danger-button");
        delete.setOnAction(e -> {
            selected = goal;
            deleteGoal();
        });
        HBox actions = new HBox(8, edit, delete);
        VBox card = new VBox(8, title, amount, eta, progress, actions);
        card.getStyleClass().add("soft-card");
        return card;
    }

    private void populate(TargetKeuangan goal) {
        selected = goal;
        titleField.setText(goal.getJudulTarget());
        savingCategoryComboBox.setValue(goal.getKategori());
        targetField.setText(String.valueOf((long) goal.getTargetNominal()));
        savedField.setText(String.valueOf((long) goal.getNominalSaatIni()));
        targetDatePicker.setValue(goal.getTanggalTarget());
        saveButton.setText("Simpan Target");
        deleteButton.setDisable(false);
        updateSavedFieldMode();
    }
}
