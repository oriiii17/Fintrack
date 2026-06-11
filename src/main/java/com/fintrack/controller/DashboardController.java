package com.fintrack.controller;

import com.fintrack.model.entity.Anggaran;
import com.fintrack.model.entity.Transaksi;
import com.fintrack.model.service.DashboardService;
import com.fintrack.model.service.DashboardSummary;
import com.fintrack.model.service.SessionService;
import com.fintrack.util.AppClock;
import com.fintrack.util.AppEvents;
import com.fintrack.util.CurrencyUtil;
import com.fintrack.util.DialogUtil;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DashboardController implements Refreshable {
    private static final Logger LOG = Logger.getLogger(DashboardController.class.getName());

    @FXML private Label activeDateLabel;
    @FXML private Label saldoLabel;
    @FXML private Label pemasukanLabel;
    @FXML private Label pengeluaranLabel;
    @FXML private Label scoreLabel;
    @FXML private BarChart<String, Number> expenseChart;
    @FXML private TableView<Transaksi> latestTable;
    @FXML private TableColumn<Transaksi, String> latestDateColumn;
    @FXML private TableColumn<Transaksi, String> latestCategoryColumn;
    @FXML private TableColumn<Transaksi, String> latestNoteColumn;
    @FXML private TableColumn<Transaksi, String> latestAmountColumn;
    @FXML private VBox budgetContainer;

    private final DashboardService dashboardService = new DashboardService();
    private final DateTimeFormatter chartFormat = DateTimeFormatter.ofPattern("dd/MM");
    private Runnable unsubscribe;

    @FXML
    private void initialize() {
        latestTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        autoResizeTable(latestTable, 8);
        setupTable();
        refresh();
        unsubscribe = AppEvents.subscribe(event -> {
            if (event.userId() == SessionService.getCurrentUserId()
                    && (event.type() == AppEvents.Type.TRANSACTION_CHANGED
                    || event.type() == AppEvents.Type.BUDGET_CHANGED
                    || event.type() == AppEvents.Type.CATEGORY_CHANGED)) {
                refresh();
            }
        });
        expenseChart.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null && unsubscribe != null) {
                unsubscribe.run();
                unsubscribe = null;
            }
        });
    }

    private void setupTable() {
        latestDateColumn.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getTanggal())));
        latestCategoryColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getKategori() == null ? "-" : data.getValue().getKategori().getNamaKategori()));
        latestNoteColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCatatan()));
        latestAmountColumn.setCellValueFactory(data -> new SimpleStringProperty((data.getValue().hitungDampakSaldo() < 0 ? "-" : "+") + CurrencyUtil.format(data.getValue().getNominal())));
    }

    @FXML
    @Override
    public void refresh() {
        LOG.info(() -> "DASH_REFRESH thread=" + Thread.currentThread().getName() + " isFx=" + Platform.isFxApplicationThread());
        Task<DashboardSummary> task = new Task<>() {
            @Override
            protected DashboardSummary call() {
                return dashboardService.buildSummary();
            }
        };
        task.setOnSucceeded(e -> renderSummary(task.getValue()));
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            LOG.log(Level.SEVERE, "DASH_REFRESH failed", ex);
            DialogUtil.error("Dashboard gagal dimuat", ex == null ? "Terjadi kesalahan." : ex.getMessage());
        });
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void renderSummary(DashboardSummary summary) {
        activeDateLabel.setText(AppClock.today().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")));
        saldoLabel.setText(CurrencyUtil.format(summary.saldo()));
        pemasukanLabel.setText(CurrencyUtil.format(summary.pemasukan()));
        pengeluaranLabel.setText(CurrencyUtil.format(summary.pengeluaran()));
        scoreLabel.setText(summary.skorFinansial() + " / 100");
        latestTable.setItems(FXCollections.observableArrayList(summary.transaksiTerbaru()));
        renderChart(summary);
        renderBudgets(summary);
    }

    private void renderChart(DashboardSummary summary) {
        expenseChart.getData().clear();
        expenseChart.setAnimated(false);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Pengeluaran");
        for (Map.Entry<LocalDate, Double> entry : summary.pengeluaranTujuhHari().entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey().format(chartFormat), entry.getValue()));
        }
        expenseChart.getData().add(series);
    }

    private void renderBudgets(DashboardSummary summary) {
        budgetContainer.getChildren().clear();
        if (summary.anggaranBulanIni().isEmpty()) {
            Label empty = new Label("Belum ada anggaran bulan ini.");
            empty.getStyleClass().add("muted-label");
            budgetContainer.getChildren().add(empty);
            return;
        }
        for (Anggaran budget : summary.anggaranBulanIni()) {
            double used = summary.pemakaianAnggaran().getOrDefault(budget.getIdKategori(), 0.0);
            double pct = budget.hitungPersentase(used);
            Label title = new Label((budget.getKategori() == null ? "Kategori" : budget.getKategori().getNamaKategori()) + " - " + budget.getStatus(used).label());
            title.getStyleClass().add("budget-item-title");
            Label value = new Label(CurrencyUtil.format(used) + " / " + CurrencyUtil.format(budget.getBatasNominal()) + " (" + Math.round(pct) + "%)");
            value.getStyleClass().add("micro-label");
            ProgressBar bar = new ProgressBar(Math.min(1.0, pct / 100.0));
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.getStyleClass().addAll("budget-progress", pct >= 100 ? "budget-progress-danger" : pct >= 80 ? "budget-progress-warning" : "budget-progress-safe");
            VBox card = new VBox(6, title, value, bar);
            card.getStyleClass().add("budget-item-box");
            budgetContainer.getChildren().add(card);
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
