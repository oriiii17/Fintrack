package com.fintrack.model.service;

import com.fintrack.config.JdbcTx;
import com.fintrack.model.dao.InsightDAO;
import com.fintrack.model.entity.Anggaran;
import com.fintrack.model.entity.Insight;
import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Transaksi;
import com.fintrack.util.AppEvents;
import com.fintrack.util.KomputasiKeuangan;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

public class InsightService {
    private final InsightDAO dao = new InsightDAO();
    private final TransactionService transactionService = new TransactionService();
    private final BudgetService budgetService = new BudgetService();

    public ArrayList<Insight> getCurrentUserInsights() {
        return new ArrayList<>(dao.getByUserId(SessionService.getCurrentUserId()));
    }

    public ArrayList<Insight> generateAndSave() {
        int userId = SessionService.getCurrentUserId();
        ArrayList<Insight> generated = generate(userId);
        JdbcTx.inTransaction(connection -> {
            dao.deleteByUserId(connection, userId);
            for (Insight insight : generated) {
                dao.tambah(connection, insight);
            }
            return null;
        });
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.INSIGHT_CHANGED, userId));
        return getCurrentUserInsights();
    }

    private ArrayList<Insight> generate(int userId) {
        ArrayList<Transaksi> transaksi = transactionService.getCurrentUserTransactions();
        ArrayList<Anggaran> budgets = budgetService.getCurrentMonthBudgets();
        double pemasukan = KomputasiKeuangan.hitungTotal(transaksi, JenisTransaksi.PEMASUKAN);
        double pengeluaran = KomputasiKeuangan.hitungTotal(transaksi, JenisTransaksi.PENGELUARAN);
        int score = KomputasiKeuangan.hitungSkorFinansial(pemasukan, pengeluaran, budgets, budgetService.usageMap(budgets));
        HashMap<String, Double> byCategory = KomputasiKeuangan.agregasiPengeluaranPerKategori(transaksi);
        TreeMap<YearMonth, Double> monthly = KomputasiKeuangan.agregasiPerBulan(transaksi);

        ArrayList<Insight> generated = new ArrayList<>();
        double ratio = pemasukan <= 0 ? 0 : (pengeluaran / pemasukan) * 100;
        generated.add(new Insight(0, userId, "Rasio pengeluaran", "Pengeluaran saat ini setara " + Math.round(ratio) + "% dari pemasukan.", "RASIO", ratio >= 90 ? "TINGGI" : ratio >= 70 ? "SEDANG" : "RENDAH", null));
        generated.add(new Insight(0, userId, "Skor finansial", "Skor finansial kamu berada di angka " + score + "/100 berdasarkan arus kas dan anggaran bulan ini.", "SKOR", score < 50 ? "TINGGI" : score < 75 ? "SEDANG" : "RENDAH", null));

        byCategory.entrySet().stream().max(Map.Entry.comparingByValue()).ifPresent(entry ->
                generated.add(new Insight(0, userId, "Pengeluaran terbesar", "Kategori terbesar adalah " + entry.getKey() + " dengan total " + Math.round(entry.getValue()) + ".", "KATEGORI", "SEDANG", null))
        );

        if (monthly.size() >= 2) {
            YearMonth last = monthly.lastKey();
            YearMonth prev = monthly.lowerKey(last);
            double delta = monthly.get(last) - monthly.get(prev);
            String message = delta >= 0 ? "Arus kas bulan ini naik " + Math.round(delta) + " dari bulan sebelumnya." : "Arus kas bulan ini turun " + Math.round(Math.abs(delta)) + " dari bulan sebelumnya.";
            generated.add(new Insight(0, userId, "Tren bulanan", message, "TREN", delta < 0 ? "SEDANG" : "RENDAH", null));
        }

        generated.sort(Comparator.comparing(Insight::getPrioritas).reversed());
        return generated;
    }

    public void delete(Insight insight) {
        if (insight != null) {
            dao.hapus(insight.getId());
            AppEvents.publish(new AppEvents.Event(AppEvents.Type.INSIGHT_CHANGED, SessionService.getCurrentUserId()));
        }
    }
}
