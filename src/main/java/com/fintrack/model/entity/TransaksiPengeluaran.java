package com.fintrack.model.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class TransaksiPengeluaran extends Transaksi {
    public TransaksiPengeluaran() {
    }

    public TransaksiPengeluaran(int id, int idUser, double nominal, LocalDate tanggal, String catatan, int idKategori, Kategori kategori, LocalDateTime createdAt) {
        super(id, idUser, nominal, tanggal, catatan, idKategori, kategori, createdAt);
    }

    @Override
    public double hitungDampakSaldo() {
        return -getNominal();
    }

    @Override
    public JenisTransaksi getJenis() {
        return JenisTransaksi.PENGELUARAN;
    }
}
