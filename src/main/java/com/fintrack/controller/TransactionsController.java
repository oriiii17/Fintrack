package com.fintrack.controller;

import com.fintrack.model.dao.DataAccessException;
import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;
import com.fintrack.model.entity.Transaksi;
import com.fintrack.model.service.CategoryService;
import com.fintrack.model.service.TransactionService;
import com.fintrack.util.AppClock;
import com.fintrack.util.CurrencyUtil;
import com.fintrack.util.DialogUtil;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

public class TransactionsController implements Refreshable {
    @FXML private ComboBox<JenisTransaksi> typeComboBox;
    @FXML private ComboBox<Kategori> categoryComboBox;
    @FXML private TextField amountField;
    @FXML private DatePicker datePicker;
    @FXML private TextField noteField;
    @FXML private Button saveButton;
    @FXML private Button deleteButton;
    @FXML private Button clearButton;
    @FXML private TextField searchField;
    @FXML private ComboBox<JenisTransaksi> filterTypeComboBox;
    @FXML private ComboBox<Kategori> filterCategoryComboBox;
    @FXML private DatePicker filterFromDatePicker;
    @FXML private DatePicker filterToDatePicker;
    @FXML private TableView<Transaksi> transactionsTable;
    @FXML private TableColumn<Transaksi, String> dateColumn;
    @FXML private TableColumn<Transaksi, String> typeColumn;
    @FXML private TableColumn<Transaksi, String> categoryColumn;
    @FXML private TableColumn<Transaksi, String> noteColumn;
    @FXML private TableColumn<Transaksi, String> amountColumn;
    @FXML private Label formHintLabel;

    private final CategoryService categoryService = new CategoryService();
    private final TransactionService transactionService = new TransactionService();
    private Transaksi selected;

    @FXML
    private void initialize() {
        transactionsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        autoResizeTable(transactionsTable, 14);

        typeComboBox.setItems(FXCollections.observableArrayList(JenisTransaksi.values()));
        filterTypeComboBox.setItems(FXCollections.observableArrayList(JenisTransaksi.values()));
        datePicker.setValue(AppClock.today());
        typeComboBox.getSelectionModel().select(JenisTransaksi.PENGELUARAN);
        typeComboBox.valueProperty().addListener((obs, old, value) -> refreshCategoryCombo());
        filterTypeComboBox.valueProperty().addListener((obs, old, value) -> refreshFilterCategoryCombo());
        setupTable();
        refreshCategoryCombo();
        refreshFilterCategoryCombo();
        loadTransactionsAsync();
    }

    @Override
    public void refresh() {
        loadTransactionsAsync();
    }

    private void setupTable() {
        dateColumn.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getTanggal())));
        typeColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getJenis().label()));
        categoryColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getKategori() == null ? "-" : data.getValue().getKategori().getNamaKategori()));
        noteColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCatatan()));
        amountColumn.setCellValueFactory(data -> new SimpleStringProperty((data.getValue().hitungDampakSaldo() < 0 ? "-" : "+") + CurrencyUtil.format(data.getValue().getNominal())));
        transactionsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, value) -> populateForm(value));
    }

    private void refreshCategoryCombo() {
        JenisTransaksi jenis = typeComboBox.getValue() == null ? JenisTransaksi.PENGELUARAN : typeComboBox.getValue();
        categoryComboBox.setItems(FXCollections.observableArrayList(categoryService.getCurrentUserCategories(jenis)));
        if (!categoryComboBox.getItems().isEmpty()) categoryComboBox.getSelectionModel().selectFirst();
    }

    private void refreshFilterCategoryCombo() {
        if (filterTypeComboBox.getValue() == null) {
            filterCategoryComboBox.setItems(FXCollections.observableArrayList(categoryService.getCurrentUserCategories()));
        } else {
            filterCategoryComboBox.setItems(FXCollections.observableArrayList(categoryService.getCurrentUserCategories(filterTypeComboBox.getValue())));
        }
    }

    @FXML
    private void handleSave() {
        try {
            double amount = CurrencyUtil.parse(amountField.getText());
            transactionService.save(selected == null ? null : selected.getId(), typeComboBox.getValue(), categoryComboBox.getValue(), amount, datePicker.getValue(), noteField.getText());
            DialogUtil.info("Berhasil", selected == null ? "Transaksi ditambahkan." : "Transaksi diperbarui.");
            clearForm();
            applyFilter();
        } catch (IllegalArgumentException e) {
            DialogUtil.error("Validasi transaksi", e.getMessage());
        } catch (DataAccessException e) {
            DialogUtil.error("Database transaksi", e.getMessage());
        } catch (RuntimeException e) {
            DialogUtil.error("Transaksi gagal", e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selected == null) {
            DialogUtil.error("Hapus transaksi", "Pilih transaksi terlebih dahulu.");
            return;
        }
        if (DialogUtil.confirm("Hapus transaksi", "Transaksi akan dihapus permanen. Lanjutkan?")) {
            try {
                transactionService.delete(selected);
                clearForm();
                applyFilter();
            } catch (DataAccessException e) {
                DialogUtil.error("Database transaksi", e.getMessage());
            } catch (RuntimeException e) {
                DialogUtil.error("Gagal menghapus", e.getMessage());
            }
        }
    }

    @FXML
    private void applyFilter() {
        Task<List<Transaksi>> task = new Task<>() {
            @Override
            protected List<Transaksi> call() {
                return transactionService.filter(
                        filterTypeComboBox.getValue(),
                        filterCategoryComboBox.getValue(),
                        filterFromDatePicker.getValue(),
                        filterToDatePicker.getValue(),
                        searchField.getText()
                );
            }
        };
        task.setOnSucceeded(e -> transactionsTable.setItems(FXCollections.observableArrayList(task.getValue())));
        task.setOnFailed(e -> DialogUtil.error("Filter gagal", task.getException() == null ? "Terjadi kesalahan." : task.getException().getMessage()));
        startDaemon(task);
    }

    @FXML
    private void clearFilter() {
        filterTypeComboBox.getSelectionModel().clearSelection();
        filterCategoryComboBox.getSelectionModel().clearSelection();
        filterFromDatePicker.setValue(null);
        filterToDatePicker.setValue(null);
        searchField.clear();
        loadTransactionsAsync();
    }

    @FXML
    private void clearForm() {
        selected = null;
        transactionsTable.getSelectionModel().clearSelection();
        typeComboBox.getSelectionModel().select(JenisTransaksi.PENGELUARAN);
        refreshCategoryCombo();
        amountField.clear();
        noteField.clear();
        datePicker.setValue(AppClock.today());
        saveButton.setText("Tambah Transaksi");
        deleteButton.setDisable(true);
        if (formHintLabel != null) {
            formHintLabel.setText("Tambah transaksi baru atau pilih baris untuk edit.");
        }
    }

    private void populateForm(Transaksi transaksi) {
        if (transaksi == null) return;
        selected = transaksi;
        typeComboBox.setValue(transaksi.getJenis());
        refreshCategoryCombo();
        categoryComboBox.setValue(transaksi.getKategori());
        amountField.setText(String.valueOf((long) transaksi.getNominal()));
        datePicker.setValue(transaksi.getTanggal());
        noteField.setText(transaksi.getCatatan());
        saveButton.setText("Simpan Perubahan");
        deleteButton.setDisable(false);
        if (formHintLabel != null) {
            formHintLabel.setText("Mode edit transaksi ID #" + transaksi.getId());
        }
    }

    private void loadTransactionsAsync() {
        Task<List<Transaksi>> task = new Task<>() {
            @Override
            protected List<Transaksi> call() {
                return transactionService.getCurrentUserTransactions();
            }
        };
        task.setOnSucceeded(e -> {
            transactionsTable.setItems(FXCollections.observableArrayList(task.getValue()));
            clearForm();
        });
        task.setOnFailed(e -> DialogUtil.error("Load transaksi gagal", task.getException() == null ? "Terjadi kesalahan." : task.getException().getMessage()));
        startDaemon(task);
    }

    private void startDaemon(Task<?> task) {
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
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
