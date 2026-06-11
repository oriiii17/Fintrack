package com.fintrack.model.report;

import com.fintrack.model.entity.Transaksi;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

public record ReportSummary(
        YearMonth periode,
        double totalPemasukan,
        double totalPengeluaran,
        double saldoBersih,
        double rataRataPengeluaranHarian,
        double rasioPengeluaran,
        String kategoriPengeluaranTerbesar,
        double nominalKategoriPengeluaranTerbesar,
        String statusFinansial,
        int jumlahTransaksi,
        ArrayList<ReportCategorySummary> kategoriSummary,
        TreeMap<java.time.LocalDate, ReportDailyTotal> harian,
        ArrayList<Transaksi> transaksi
) {
    public boolean kosong() {
        return jumlahTransaksi <= 0;
    }

    public List<Transaksi> transaksiView() {
        return transaksi == null ? List.of() : List.copyOf(transaksi);
    }
}
