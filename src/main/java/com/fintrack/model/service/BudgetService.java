package com.fintrack.model.service;

import com.fintrack.model.dao.AnggaranDAO;
import com.fintrack.model.entity.Anggaran;
import com.fintrack.model.entity.BudgetNotification;
import com.fintrack.model.entity.Kategori;
import com.fintrack.model.entity.Transaksi;
import com.fintrack.util.AppClock;
import com.fintrack.util.AppEvents;
import com.fintrack.util.KomputasiKeuangan;
import com.fintrack.util.ValidationUtil;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.PriorityQueue;

public class BudgetService {
    private final AnggaranDAO dao = new AnggaranDAO();
    private final TransactionService transactionService = new TransactionService();

    public ArrayList<Anggaran> getCurrentMonthBudgets() {
        LocalDate now = AppClock.today();
        return new ArrayList<>(dao.getByUserAndMonth(SessionService.getCurrentUserId(), now.getMonthValue(), now.getYear()));
    }

    public ArrayList<Anggaran> getBudgets(int bulan, int tahun) {
        return new ArrayList<>(dao.getByUserAndMonth(SessionService.getCurrentUserId(), bulan, tahun));
    }

    public ArrayList<Anggaran> getAllBudgets() {
        return new ArrayList<>(dao.getByUserId(SessionService.getCurrentUserId()));
    }

    public Anggaran save(Integer id, Kategori kategori, int bulan, int tahun, double limit) {
        ValidationUtil.require(kategori != null, "Kategori anggaran wajib dipilih.");
        ValidationUtil.require(bulan >= 1 && bulan <= 12, "Bulan harus 1-12.");
        ValidationUtil.require(tahun >= 2000, "Tahun tidak valid.");
        ValidationUtil.require(limit > 0, "Batas nominal harus lebih dari 0.");
        Anggaran anggaran = new Anggaran(id == null ? 0 : id, SessionService.getCurrentUserId(), kategori.getId(), kategori, bulan, tahun, limit, null);
        if (id == null || id <= 0) {
            dao.tambah(anggaran);
        } else {
            dao.edit(anggaran);
        }
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.BUDGET_CHANGED, SessionService.getCurrentUserId()));
        return anggaran;
    }

    public void delete(Anggaran anggaran) {
        ValidationUtil.require(anggaran != null, "Pilih anggaran yang akan dihapus.");
        dao.hapus(anggaran.getId());
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.BUDGET_CHANGED, SessionService.getCurrentUserId()));
    }

    public double usedAmount(Anggaran anggaran) {
        ArrayList<Transaksi> transactions = transactionService.getCurrentUserTransactions(anggaran.getBulan(), anggaran.getTahun());
        return KomputasiKeuangan.totalPengeluaranBulanKategori(transactions, anggaran.getIdKategori(), anggaran.getBulan(), anggaran.getTahun());
    }

    public HashMap<Integer, Double> usageMap(ArrayList<Anggaran> budgets) {
        HashMap<Integer, Double> map = new HashMap<>();
        for (Anggaran budget : budgets) {
            map.put(budget.getIdKategori(), usedAmount(budget));
        }
        return map;
    }

    public PriorityQueue<BudgetNotification> notifications(ArrayList<Anggaran> budgets) {
        PriorityQueue<BudgetNotification> queue = new PriorityQueue<>();
        for (Anggaran anggaran : budgets) {
            queue.add(new BudgetNotification(anggaran, usedAmount(anggaran)));
        }
        return queue;
    }
}
