package com.fintrack.model.service;

import com.fintrack.model.dao.TransaksiDAO;
import com.fintrack.model.entity.Anggaran;
import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Transaksi;
import com.fintrack.util.AppClock;
import com.fintrack.util.KomputasiKeuangan;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.TreeMap;
import java.util.logging.Logger;

public class DashboardService {
    private static final Logger LOG = Logger.getLogger(DashboardService.class.getName());

    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final TransactionService transactionService = new TransactionService();
    private final BudgetService budgetService = new BudgetService();

    public DashboardSummary buildSummary() {
        int userId = SessionService.getCurrentUserId();
        ArrayList<Transaksi> transaksi = transactionService.getCurrentUserTransactions();
        ArrayList<Anggaran> anggaran = budgetService.getCurrentMonthBudgets();
        HashMap<Integer, Double> usage = budgetService.usageMap(anggaran);
        double pemasukan = KomputasiKeuangan.hitungTotal(transaksi, JenisTransaksi.PEMASUKAN);
        double pengeluaran = KomputasiKeuangan.hitungTotal(transaksi, JenisTransaksi.PENGELUARAN);
        double saldo = KomputasiKeuangan.hitungSaldoBerjalan(transaksi);
        int score = KomputasiKeuangan.hitungSkorFinansial(pemasukan, pengeluaran, anggaran, usage);

        LocalDate end = AppClock.today();
        LocalDate start = end.minusDays(6);
        TreeMap<LocalDate, Double> chart = new TreeMap<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            chart.put(d, 0.0);
        }
        chart.putAll(transaksiDAO.getExpenseTotalsByDate(userId, start, end));

        ArrayList<Transaksi> latest = new ArrayList<>(transaksi.stream().limit(8).toList());
        LOG.info(() -> "DASH_SUMMARY user=" + userId
                + " txCount=" + transaksi.size()
                + " start=" + start
                + " end=" + end
                + " chartPoints=" + chart.size());
        return new DashboardSummary(saldo, pemasukan, pengeluaran, score, latest, anggaran, usage, chart);
    }
}
