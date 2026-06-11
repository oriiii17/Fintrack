package com.fintrack.model.service;

import com.fintrack.model.dao.TargetKeuanganDAO;
import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;
import com.fintrack.model.entity.TargetKeuangan;
import com.fintrack.model.entity.Transaksi;
import com.fintrack.util.AppEvents;
import com.fintrack.util.ValidationUtil;

import java.time.LocalDate;
import java.util.ArrayList;

public class GoalService {
    private final TargetKeuanganDAO dao = new TargetKeuanganDAO();
    private final TransactionService transactionService = new TransactionService();

    public ArrayList<TargetKeuangan> getCurrentUserGoals() {
        refreshProgressFromIncome();
        return new ArrayList<>(dao.getByUserId(SessionService.getCurrentUserId()));
    }

    public TargetKeuangan save(Integer id, String title, Kategori savingCategory, double target, double current, LocalDate date) {
        ValidationUtil.require(!ValidationUtil.isBlank(title), "Judul target wajib diisi.");
        ValidationUtil.require(target > 0, "Target nominal harus lebih dari 0.");
        ValidationUtil.require(current >= 0, "Nominal terkumpul tidak boleh negatif.");
        Integer idKategori = savingCategory == null ? null : savingCategory.getId();
        TargetKeuangan goal = new TargetKeuangan(id == null ? 0 : id, SessionService.getCurrentUserId(), idKategori, savingCategory, title.trim(), target, current, date, null);
        if (id == null || id <= 0) {
            dao.tambah(goal);
        } else {
            dao.edit(goal);
        }
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.GOAL_CHANGED, SessionService.getCurrentUserId()));
        return goal;
    }

    public void delete(TargetKeuangan goal) {
        ValidationUtil.require(goal != null, "Pilih target yang akan dihapus.");
        dao.hapus(goal.getId());
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.GOAL_CHANGED, SessionService.getCurrentUserId()));
    }

    public void refreshProgressFromIncome() {
        ArrayList<TargetKeuangan> goals = new ArrayList<>(dao.getByUserId(SessionService.getCurrentUserId()));
        ArrayList<Transaksi> transactions = transactionService.getCurrentUserTransactions();
        for (TargetKeuangan goal : goals) {
            if (goal.getIdKategori() == null) continue;
            double total = transactions.stream()
                    .filter(t -> t.getJenis() == JenisTransaksi.PEMASUKAN)
                    .filter(t -> t.getIdKategori() == goal.getIdKategori())
                    .mapToDouble(Transaksi::getNominal)
                    .sum();
            goal.setNominalSaatIni(total);
            dao.edit(goal);
        }
    }
}
