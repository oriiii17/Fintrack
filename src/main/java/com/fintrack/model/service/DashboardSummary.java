package com.fintrack.model.service;

import com.fintrack.model.entity.Anggaran;
import com.fintrack.model.entity.Transaksi;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.TreeMap;

public record DashboardSummary(
        double saldo,
        double pemasukan,
        double pengeluaran,
        int skorFinansial,
        ArrayList<Transaksi> transaksiTerbaru,
        ArrayList<Anggaran> anggaranBulanIni,
        HashMap<Integer, Double> pemakaianAnggaran,
        TreeMap<LocalDate, Double> pengeluaranTujuhHari
) {
}
