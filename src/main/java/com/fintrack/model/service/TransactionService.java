package com.fintrack.model.service;

import com.fintrack.model.dao.TransaksiDAO;
import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;
import com.fintrack.model.entity.Transaksi;
import com.fintrack.model.entity.TransaksiPemasukan;
import com.fintrack.model.entity.TransaksiPengeluaran;
import com.fintrack.util.AppEvents;
import com.fintrack.util.ValidationUtil;

import java.time.LocalDate;
import java.util.ArrayList;

public class TransactionService {
    private final TransaksiDAO dao = new TransaksiDAO();

    public ArrayList<Transaksi> getCurrentUserTransactions() {
        return new ArrayList<>(dao.getByUserId(SessionService.getCurrentUserId()));
    }

    public ArrayList<Transaksi> getCurrentUserTransactions(int bulan, int tahun) {
        return new ArrayList<>(dao.getByUserAndMonth(SessionService.getCurrentUserId(), bulan, tahun));
    }

    public ArrayList<Transaksi> filter(JenisTransaksi jenis, Kategori kategori, LocalDate dari, LocalDate sampai, String keyword) {
        return new ArrayList<>(dao.filter(
                SessionService.getCurrentUserId(),
                jenis,
                kategori == null ? null : kategori.getId(),
                dari,
                sampai,
                keyword
        ));
    }

    public Transaksi save(Integer id, JenisTransaksi jenis, Kategori kategori, double nominal, LocalDate tanggal, String catatan) {
        ValidationUtil.require(jenis != null, "Jenis transaksi wajib dipilih.");
        ValidationUtil.require(kategori != null, "Kategori wajib dipilih.");
        ValidationUtil.require(nominal > 0, "Nominal harus lebih dari 0.");
        ValidationUtil.require(tanggal != null, "Tanggal wajib dipilih.");

        Transaksi transaksi = build(id == null ? 0 : id, jenis, kategori, nominal, tanggal, catatan);
        if (id == null || id <= 0) {
            dao.tambah(transaksi);
        } else {
            dao.edit(transaksi);
        }
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.TRANSACTION_CHANGED, SessionService.getCurrentUserId()));
        return dao.cariById(transaksi.getId());
    }

    public void delete(Transaksi transaksi) {
        ValidationUtil.require(transaksi != null, "Pilih transaksi yang akan dihapus.");
        dao.hapus(transaksi.getId());
        AppEvents.publish(new AppEvents.Event(AppEvents.Type.TRANSACTION_CHANGED, SessionService.getCurrentUserId()));
    }

    private Transaksi build(int id, JenisTransaksi jenis, Kategori kategori, double nominal, LocalDate tanggal, String catatan) {
        int userId = SessionService.getCurrentUserId();
        if (jenis == JenisTransaksi.PEMASUKAN) {
            return new TransaksiPemasukan(id, userId, nominal, tanggal, catatan, kategori.getId(), kategori, null);
        }
        return new TransaksiPengeluaran(id, userId, nominal, tanggal, catatan, kategori.getId(), kategori, null);
    }
}
