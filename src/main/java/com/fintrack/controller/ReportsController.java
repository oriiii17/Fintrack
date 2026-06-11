package com.fintrack.controller;

import com.fintrack.model.entity.Transaksi;
import com.fintrack.model.report.ReportCategorySummary;
import com.fintrack.model.report.ReportDailyTotal;
import com.fintrack.model.report.ReportSummary;
import com.fintrack.model.service.ReportService;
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
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class ReportsController implements Refreshable {
    @FXML private ComboBox<Integer> reportMonthComboBox;
    @FXML private TextField reportYearField;
    @FXML private Button generateButton;

    @FXML private Label periodLabel;
    @FXML private Label totalIncomeLabel;
    @FXML private Label totalExpenseLabel;
    @FXML private Label netBalanceLabel;
    @FXML private Label transactionCountLabel;
    @FXML private Label avgDailyExpenseLabel;
    @FXML private Label largestExpenseCategoryLabel;
    @FXML private Label reportStatusLabel;

    @FXML private BarChart<String, Number> reportChart;

    @FXML private TableView<ReportCategorySummary> categorySummaryTable;
    @FXML private TableColumn<ReportCategorySummary, String> reportCategoryColumn;
    @FXML private TableColumn<ReportCategorySummary, String> reportTypeColumn;
    @FXML private TableColumn<ReportCategorySummary, String> reportTotalColumn;
    @FXML private TableColumn<ReportCategorySummary, String> reportPercentColumn;

    @FXML private TableView<Transaksi> reportTransactionsTable;
    @FXML private TableColumn<Transaksi, String> reportDateColumn;
    @FXML private TableColumn<Transaksi, String> reportTransactionTypeColumn;
    @FXML private TableColumn<Transaksi, String> reportTransactionCategoryColumn;
    @FXML private TableColumn<Transaksi, String> reportNoteColumn;
    @FXML private TableColumn<Transaksi, String> reportAmountColumn;

    private final ReportService reportService = new ReportService();
    private final DateTimeFormatter chartFormatter = DateTimeFormatter.ofPattern("dd/MM");
    private final DateTimeFormatter tableDateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private ReportSummary lastSummary;
    private Runnable unsubscribe;
    private boolean loading;

    @FXML
    private void initialize() {
        reportMonthComboBox.setItems(FXCollections.observableArrayList(1,2,3,4,5,6,7,8,9,10,11,12));
        reportMonthComboBox.setValue(AppClock.today().getMonthValue());
        reportYearField.setText(String.valueOf(AppClock.today().getYear()));

        setupTables();
        generateReport();

        unsubscribe = AppEvents.subscribe(event -> {
            if (event.userId() == SessionService.getCurrentUserId()
                    && (event.type() == AppEvents.Type.TRANSACTION_CHANGED
                    || event.type() == AppEvents.Type.CATEGORY_CHANGED
                    || event.type() == AppEvents.Type.BUDGET_CHANGED)) {
                generateReport();
            }
        });

        reportChart.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null && unsubscribe != null) {
                unsubscribe.run();
                unsubscribe = null;
            }
        });
    }

    @Override
    public void refresh() {
        if (lastSummary == null && !loading) {
            generateReport();
        }
    }

    private void setupTables() {
        categorySummaryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        reportTransactionsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        autoResizeTable(categorySummaryTable, 8);
        autoResizeTable(reportTransactionsTable, 12);

        reportCategoryColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().namaKategori()));
        reportTypeColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().jenis().label()));
        reportTotalColumn.setCellValueFactory(data -> new SimpleStringProperty(CurrencyUtil.format(data.getValue().total())));
        reportPercentColumn.setCellValueFactory(data -> new SimpleStringProperty(String.format(Locale.ROOT, "%.1f%%", data.getValue().persentase())));

        reportDateColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTanggal() == null ? "-" : data.getValue().getTanggal().format(tableDateFormatter)));
        reportTransactionTypeColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getJenis().label()));
        reportTransactionCategoryColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getKategori() == null ? "-" : data.getValue().getKategori().getNamaKategori()));
        reportNoteColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCatatan()));
        reportAmountColumn.setCellValueFactory(data -> new SimpleStringProperty((data.getValue().hitungDampakSaldo() < 0 ? "-" : "+") + CurrencyUtil.format(data.getValue().getNominal())));
    }

    @FXML
    private void generateReport() {
        if (loading) {
            return;
        }

        int month = reportMonthComboBox.getValue() == null ? AppClock.today().getMonthValue() : reportMonthComboBox.getValue();
        int year;
        try {
            year = parseYear();
        } catch (IllegalArgumentException e) {
            DialogUtil.error("Filter laporan", e.getMessage());
            return;
        }

        setLoading(true);
        Task<ReportSummary> task = new Task<>() {
            @Override
            protected ReportSummary call() {
                return reportService.buildMonthlyReport(month, year);
            }
        };

        task.setOnSucceeded(event -> {
            setLoading(false);
            render(task.getValue());
        });

        task.setOnFailed(event -> {
            setLoading(false);
            Throwable error = task.getException();
            DialogUtil.error("Laporan gagal dimuat", error == null ? "Terjadi kesalahan tidak diketahui." : error.getMessage());
        });

        Thread thread = new Thread(task, "fintrack-report-loader");
        thread.setDaemon(true);
        thread.start();
    }

    private int parseYear() {
        try {
            int year = Integer.parseInt(reportYearField.getText().trim());
            if (year < 2000 || year > 2100) {
                throw new IllegalArgumentException("Tahun harus berada di antara 2000 sampai 2100.");
            }
            return year;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Tahun laporan harus berupa angka.");
        }
    }

    private void render(ReportSummary summary) {
        lastSummary = summary;
        YearMonth periode = summary.periode();
        String monthName = Month.of(periode.getMonthValue()).getDisplayName(TextStyle.FULL, new Locale("id", "ID"));
        periodLabel.setText(monthName + " " + periode.getYear());
        totalIncomeLabel.setText(CurrencyUtil.format(summary.totalPemasukan()));
        totalExpenseLabel.setText(CurrencyUtil.format(summary.totalPengeluaran()));
        netBalanceLabel.setText(CurrencyUtil.format(summary.saldoBersih()));
        transactionCountLabel.setText(summary.jumlahTransaksi() + " transaksi");
        avgDailyExpenseLabel.setText(CurrencyUtil.format(summary.rataRataPengeluaranHarian()));
        largestExpenseCategoryLabel.setText(summary.kategoriPengeluaranTerbesar() + " - " + CurrencyUtil.format(summary.nominalKategoriPengeluaranTerbesar()));
        reportStatusLabel.setText(summary.statusFinansial());
        categorySummaryTable.setItems(FXCollections.observableArrayList(summary.kategoriSummary()));
        reportTransactionsTable.setItems(FXCollections.observableArrayList(summary.transaksi()));
        renderChart(summary.harian());
    }

    private void renderChart(TreeMap<LocalDate, ReportDailyTotal> dailyTotals) {
        reportChart.getData().clear();
        reportChart.setAnimated(false);

        XYChart.Series<String, Number> incomeSeries = new XYChart.Series<>();
        incomeSeries.setName("Pemasukan");

        XYChart.Series<String, Number> expenseSeries = new XYChart.Series<>();
        expenseSeries.setName("Pengeluaran");

        for (Map.Entry<LocalDate, ReportDailyTotal> entry : dailyTotals.entrySet()) {
            String label = entry.getKey().format(chartFormatter);
            incomeSeries.getData().add(new XYChart.Data<>(label, entry.getValue().pemasukan()));
            expenseSeries.getData().add(new XYChart.Data<>(label, entry.getValue().pengeluaran()));
        }

        reportChart.getData().setAll(incomeSeries, expenseSeries);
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

    private void setLoading(boolean loading) {
        this.loading = loading;
        generateButton.setDisable(loading);
    }
}
