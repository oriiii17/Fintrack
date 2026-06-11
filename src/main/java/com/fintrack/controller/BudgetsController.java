package com.fintrack.controller;

import com.fintrack.model.entity.Anggaran;
import com.fintrack.model.entity.BudgetNotification;
import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;
import com.fintrack.model.service.BudgetService;
import com.fintrack.model.service.CategoryService;
import com.fintrack.model.service.SessionService;
import com.fintrack.util.AppClock;
import com.fintrack.util.AppEvents;
import com.fintrack.util.CurrencyUtil;
import com.fintrack.util.DialogUtil;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public class BudgetsController implements Refreshable {
    @FXML private TextField categoryNameField;
    @FXML private ComboBox<JenisTransaksi> categoryTypeComboBox;
    @FXML private Button saveCategoryButton;
    @FXML private Button deleteCategoryButton;
    @FXML private TableView<Kategori> categoryTable;
    @FXML private TableColumn<Kategori, String> categoryNameColumn;
    @FXML private TableColumn<Kategori, String> categoryTypeColumn;

    @FXML private ComboBox<Kategori> budgetCategoryComboBox;
    @FXML private ComboBox<Integer> budgetMonthComboBox;
    @FXML private TextField budgetYearField;
    @FXML private TextField budgetLimitField;
    @FXML private Button saveBudgetButton;
    @FXML private Button deleteBudgetButton;
    @FXML private TableView<Anggaran> budgetTable;
    @FXML private TableColumn<Anggaran, String> budgetCategoryColumn;
    @FXML private TableColumn<Anggaran, String> budgetPeriodColumn;
    @FXML private TableColumn<Anggaran, String> budgetLimitColumn;
    @FXML private TableColumn<Anggaran, String> budgetUsedColumn;
    @FXML private TableColumn<Anggaran, String> budgetStatusColumn;
    @FXML private VBox notificationsContainer;

    private final CategoryService categoryService = new CategoryService();
    private final BudgetService budgetService = new BudgetService();
    private Runnable unsubscribe;
    private Kategori selectedCategory;
    private Anggaran selectedBudget;

    private Map<Integer, Double> budgetUsageById = new HashMap<>();

    private record BudgetPageData(
            List<Kategori> categories,
            List<Kategori> expenseCategories,
            List<Anggaran> budgets,
            Map<Integer, Double> usageByBudgetId,
            PriorityQueue<BudgetNotification> notifications
    ) {}

    @FXML
    private void initialize() {
        autoResizeTable(categoryTable, 10);
        autoResizeTable(budgetTable, 10);
        categoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        budgetTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        categoryTypeComboBox.setItems(FXCollections.observableArrayList(JenisTransaksi.values()));
        categoryTypeComboBox.getSelectionModel().select(JenisTransaksi.PENGELUARAN);
        budgetMonthComboBox.setItems(FXCollections.observableArrayList(1,2,3,4,5,6,7,8,9,10,11,12));
        budgetMonthComboBox.setValue(AppClock.today().getMonthValue());
        budgetYearField.setText(String.valueOf(AppClock.today().getYear()));
        setupTables();
        loadDataAsync();

        unsubscribe = AppEvents.subscribe(event -> {
            if (event.userId() == SessionService.getCurrentUserId()
                    && (event.type() == AppEvents.Type.TRANSACTION_CHANGED
                    || event.type() == AppEvents.Type.BUDGET_CHANGED
                    || event.type() == AppEvents.Type.CATEGORY_CHANGED)) {
                loadDataAsync();
            }
        });

        budgetTable.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null && unsubscribe != null) {
                unsubscribe.run();
                unsubscribe = null;
            }
        });
    }

    @Override
    public void refresh() {
        loadDataAsync();
    }

    private void setupTables() {
        categoryNameColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getNamaKategori()));
        categoryTypeColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getJenis().label()));
        categoryTable.getSelectionModel().selectedItemProperty().addListener((obs, old, value) -> populateCategory(value));

        budgetCategoryColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getKategori() == null ? "-" : data.getValue().getKategori().getNamaKategori()));
        budgetPeriodColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getBulan() + "/" + data.getValue().getTahun()));
        budgetLimitColumn.setCellValueFactory(data -> new SimpleStringProperty(CurrencyUtil.format(data.getValue().getBatasNominal())));
        budgetUsedColumn.setCellValueFactory(data -> new SimpleStringProperty(CurrencyUtil.format(budgetUsageById.getOrDefault(data.getValue().getId(), 0.0))));
        budgetStatusColumn.setCellValueFactory(data -> {
            double used = budgetUsageById.getOrDefault(data.getValue().getId(), 0.0);
            return new SimpleStringProperty(data.getValue().getStatus(used).label());
        });
        budgetTable.getSelectionModel().selectedItemProperty().addListener((obs, old, value) -> populateBudget(value));
    }

    @FXML
    private void saveCategory() {
        try {
            if (selectedCategory == null) {
                categoryService.add(categoryNameField.getText(), categoryTypeComboBox.getValue(), null, null);
            } else {
                categoryService.edit(selectedCategory, categoryNameField.getText(), categoryTypeComboBox.getValue(), selectedCategory.getIkon(), selectedCategory.getWarna());
            }
            clearCategoryForm();
            loadDataAsync();
        } catch (RuntimeException e) {
            DialogUtil.error("Kategori gagal disimpan", e.getMessage());
        }
    }

    @FXML
    private void deleteCategory() {
        if (selectedCategory == null) {
            DialogUtil.error("Hapus kategori", "Pilih kategori terlebih dahulu.");
            return;
        }

        try {
            var usage = categoryService.usage(selectedCategory);
            String message = "Kategori '" + selectedCategory.getNamaKategori() + "' akan dihapus.\n\n"
                    + "Penyesuaian otomatis yang dilakukan:\n"
                    + "• " + usage.transaksiCount() + " transaksi akan dipindahkan ke kategori pengganti otomatis.\n"
                    + "• " + usage.anggaranCount() + " anggaran pada kategori ini akan dihapus.\n"
                    + "• " + usage.targetCount() + " target terkait akan dilepas dari kategori ini.\n\n"
                    + "Lanjutkan hapus kategori?";

            if (!DialogUtil.confirm("Konfirmasi hapus kategori", message)) {
                return;
            }

            var result = categoryService.deleteWithAdjustment(selectedCategory);
            DialogUtil.info(
                    "Kategori dihapus",
                    "Kategori berhasil dihapus.\n"
                            + "Transaksi dipindahkan: " + result.transactionsReassigned() + " ke kategori '" + result.fallbackCategoryName() + "'.\n"
                            + "Anggaran dihapus: " + result.budgetsDeleted() + ".\n"
                            + "Target dilepas: " + result.targetsDetached() + "."
            );
            clearCategoryForm();
            clearBudgetForm();
            loadDataAsync();
        } catch (RuntimeException e) {
            DialogUtil.error("Kategori gagal dihapus", e.getMessage());
        }
    }

    @FXML
    private void saveBudget() {
        try {
            int year = Integer.parseInt(budgetYearField.getText().trim());
            double limit = CurrencyUtil.parse(budgetLimitField.getText());
            budgetService.save(selectedBudget == null ? null : selectedBudget.getId(), budgetCategoryComboBox.getValue(), budgetMonthComboBox.getValue(), year, limit);
            clearBudgetForm();
            loadDataAsync();
        } catch (RuntimeException e) {
            DialogUtil.error("Anggaran gagal disimpan", e.getMessage());
        }
    }

    @FXML
    private void deleteBudget() {
        if (selectedBudget == null) return;
        if (DialogUtil.confirm("Hapus anggaran", "Anggaran akan dihapus permanen. Lanjutkan?")) {
            try {
                budgetService.delete(selectedBudget);
                clearBudgetForm();
                loadDataAsync();
            } catch (RuntimeException e) {
                DialogUtil.error("Anggaran gagal dihapus", e.getMessage());
            }
        }
    }

    @FXML
    private void clearCategoryForm() {
        selectedCategory = null;
        categoryTable.getSelectionModel().clearSelection();
        categoryNameField.clear();
        categoryTypeComboBox.getSelectionModel().select(JenisTransaksi.PENGELUARAN);
        saveCategoryButton.setText("Tambah Kategori");
        deleteCategoryButton.setDisable(true);
    }

    @FXML
    private void clearBudgetForm() {
        selectedBudget = null;
        budgetTable.getSelectionModel().clearSelection();
        if (!budgetCategoryComboBox.getItems().isEmpty()) budgetCategoryComboBox.getSelectionModel().selectFirst();
        budgetMonthComboBox.setValue(AppClock.today().getMonthValue());
        budgetYearField.setText(String.valueOf(AppClock.today().getYear()));
        budgetLimitField.clear();
        saveBudgetButton.setText("Tambah Anggaran");
        deleteBudgetButton.setDisable(true);
    }

    private void populateCategory(Kategori kategori) {
        if (kategori == null) return;
        selectedCategory = kategori;
        categoryNameField.setText(kategori.getNamaKategori());
        categoryTypeComboBox.setValue(kategori.getJenis());
        saveCategoryButton.setText("Simpan Kategori");
        deleteCategoryButton.setDisable(false);
    }

    private void populateBudget(Anggaran anggaran) {
        if (anggaran == null) return;
        selectedBudget = anggaran;
        budgetCategoryComboBox.setValue(anggaran.getKategori());
        budgetMonthComboBox.setValue(anggaran.getBulan());
        budgetYearField.setText(String.valueOf(anggaran.getTahun()));
        budgetLimitField.setText(String.valueOf((long) anggaran.getBatasNominal()));
        saveBudgetButton.setText("Simpan Anggaran");
        deleteBudgetButton.setDisable(false);
    }

    private void loadDataAsync() {
        Task<BudgetPageData> task = new Task<>() {
            @Override
            protected BudgetPageData call() {
                ArrayList<Kategori> categories = categoryService.getCurrentUserCategories();
                ArrayList<Kategori> expenseCategories = categoryService.getCurrentUserCategories(JenisTransaksi.PENGELUARAN);
                ArrayList<Anggaran> budgets = budgetService.getAllBudgets();
                Map<Integer, Double> usage = new HashMap<>();
                for (Anggaran budget : budgets) {
                    usage.put(budget.getId(), budgetService.usedAmount(budget));
                }
                PriorityQueue<BudgetNotification> notifications = budgetService.notifications(budgetService.getCurrentMonthBudgets());
                return new BudgetPageData(categories, expenseCategories, budgets, usage, notifications);
            }
        };
        task.setOnSucceeded(e -> applyData(task.getValue()));
        task.setOnFailed(e -> DialogUtil.error("Anggaran gagal dimuat", task.getException() == null ? "Terjadi kesalahan." : task.getException().getMessage()));
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void applyData(BudgetPageData data) {
        categoryTable.setItems(FXCollections.observableArrayList(data.categories()));
        budgetCategoryComboBox.setItems(FXCollections.observableArrayList(data.expenseCategories()));
        if (!budgetCategoryComboBox.getItems().isEmpty() && selectedBudget == null) budgetCategoryComboBox.getSelectionModel().selectFirst();
        budgetUsageById = new HashMap<>(data.usageByBudgetId());
        budgetTable.setItems(FXCollections.observableArrayList(data.budgets()));
        renderNotifications(data.notifications());
        deleteCategoryButton.setDisable(selectedCategory == null);
        deleteBudgetButton.setDisable(selectedBudget == null);
    }

    private void renderNotifications(PriorityQueue<BudgetNotification> queue) {
        notificationsContainer.getChildren().clear();
        if (queue == null || queue.isEmpty()) {
            Label empty = new Label("Belum ada notifikasi anggaran bulan ini.");
            empty.getStyleClass().add("muted-label");
            notificationsContainer.getChildren().add(empty);
            return;
        }
        PriorityQueue<BudgetNotification> copy = new PriorityQueue<>(queue);
        while (!copy.isEmpty()) {
            BudgetNotification notification = copy.poll();
            Label title = new Label(notification.message());
            title.getStyleClass().add("budget-item-title");
            ProgressBar progress = new ProgressBar(Math.min(1.0, notification.getAnggaran().hitungPersentase(notification.getTerpakai()) / 100.0));
            progress.setMaxWidth(Double.MAX_VALUE);
            VBox box = new VBox(8, title, progress);
            box.getStyleClass().add("budget-item-box");
            notificationsContainer.getChildren().add(box);
        }
    }

    private void autoResizeTable(TableView<?> table, int maxVisibleRows) {
        final double rowHeight = 50;
        final double headerHeight = 52;
        final double padding = 6;
        table.setFixedCellSize(rowHeight);
        table.setMinHeight(headerHeight + rowHeight + padding);
        table.prefHeightProperty().bind(
                Bindings.createDoubleBinding(
                        () -> {
                            int itemCount = table.getItems() == null ? 0 : table.getItems().size();
                            int visibleRows = Math.max(1, Math.min(itemCount, maxVisibleRows));
                            return headerHeight + padding + (visibleRows * rowHeight);
                        },
                        table.itemsProperty()
                )
        );
        table.maxHeightProperty().bind(table.prefHeightProperty());
    }
}
