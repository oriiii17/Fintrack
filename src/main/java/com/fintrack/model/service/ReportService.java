package com.fintrack.model.service;

import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;
import com.fintrack.model.entity.Transaksi;
import com.fintrack.model.report.ReportCategorySummary;
import com.fintrack.model.report.ReportDailyTotal;
import com.fintrack.model.report.ReportSummary;
import com.fintrack.util.KomputasiKeuangan;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

public class ReportService {
    private final TransactionService transactionService = new TransactionService();

    public ReportSummary buildMonthlyReport(int bulan, int tahun) {
        if (bulan < 1 || bulan > 12) {
            throw new IllegalArgumentException("Bulan harus berada di antara 1 sampai 12.");
        }
        if (tahun < 2000 || tahun > 2100) {
            throw new IllegalArgumentException("Tahun harus berada di antara 2000 sampai 2100.");
        }

        YearMonth periode = YearMonth.of(tahun, bulan);
        ArrayList<Transaksi> transaksi = transactionService.getCurrentUserTransactions(bulan, tahun);

        double pemasukan = KomputasiKeuangan.hitungTotal(transaksi, JenisTransaksi.PEMASUKAN);
        double pengeluaran = KomputasiKeuangan.hitungTotal(transaksi, JenisTransaksi.PENGELUARAN);
        double saldoBersih = pemasukan - pengeluaran;
        double rataRataPengeluaranHarian = periode.lengthOfMonth() == 0 ? 0 : pengeluaran / periode.lengthOfMonth();
        double rasioPengeluaran = pemasukan <= 0 ? 0 : (pengeluaran / pemasukan) * 100.0;

        ArrayList<ReportCategorySummary> kategoriSummary = buildCategorySummary(transaksi, pemasukan, pengeluaran);
        ReportCategorySummary kategoriTerbesar = kategoriSummary.stream()
                .filter(item -> item.jenis() == JenisTransaksi.PENGELUARAN)
                .max(Comparator.comparingDouble(ReportCategorySummary::total))
                .orElse(null);

        TreeMap<LocalDate, ReportDailyTotal> harian = buildDailyTotals(periode, transaksi);
        String status = determineStatus(pemasukan, pengeluaran, transaksi.size());

        return new ReportSummary(
                periode,
                pemasukan,
                pengeluaran,
                saldoBersih,
                rataRataPengeluaranHarian,
                rasioPengeluaran,
                kategoriTerbesar == null ? "-" : kategoriTerbesar.namaKategori(),
                kategoriTerbesar == null ? 0 : kategoriTerbesar.total(),
                status,
                transaksi.size(),
                kategoriSummary,
                harian,
                transaksi
        );
    }

    private ArrayList<ReportCategorySummary> buildCategorySummary(ArrayList<Transaksi> transaksi, double totalPemasukan, double totalPengeluaran) {
        Map<String, Double> pemasukanMap = new HashMap<>();
        Map<String, Double> pengeluaranMap = new HashMap<>();

        for (Transaksi item : transaksi) {
            Kategori kategori = item.getKategori();
            String namaKategori = kategori == null ? "Tanpa kategori" : kategori.getNamaKategori();
            if (item.getJenis() == JenisTransaksi.PEMASUKAN) {
                pemasukanMap.merge(namaKategori, item.getNominal(), Double::sum);
            } else {
                pengeluaranMap.merge(namaKategori, item.getNominal(), Double::sum);
            }
        }

        ArrayList<ReportCategorySummary> result = new ArrayList<>();
        pemasukanMap.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .forEach(entry -> result.add(new ReportCategorySummary(
                        entry.getKey(),
                        JenisTransaksi.PEMASUKAN,
                        entry.getValue(),
                        totalPemasukan <= 0 ? 0 : (entry.getValue() / totalPemasukan) * 100.0
                )));

        pengeluaranMap.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .forEach(entry -> result.add(new ReportCategorySummary(
                        entry.getKey(),
                        JenisTransaksi.PENGELUARAN,
                        entry.getValue(),
                        totalPengeluaran <= 0 ? 0 : (entry.getValue() / totalPengeluaran) * 100.0
                )));

        return result;
    }

    private TreeMap<LocalDate, ReportDailyTotal> buildDailyTotals(YearMonth periode, ArrayList<Transaksi> transaksi) {
        TreeMap<LocalDate, ReportDailyTotal> result = new TreeMap<>();
        for (int day = 1; day <= periode.lengthOfMonth(); day++) {
            LocalDate tanggal = periode.atDay(day);
            result.put(tanggal, new ReportDailyTotal(tanggal, 0, 0));
        }

        for (Transaksi item : transaksi) {
            LocalDate tanggal = item.getTanggal();
            if (tanggal == null || !YearMonth.from(tanggal).equals(periode)) {
                continue;
            }
            ReportDailyTotal old = result.getOrDefault(tanggal, new ReportDailyTotal(tanggal, 0, 0));
            if (item.getJenis() == JenisTransaksi.PEMASUKAN) {
                result.put(tanggal, new ReportDailyTotal(tanggal, old.pemasukan() + item.getNominal(), old.pengeluaran()));
            } else {
                result.put(tanggal, new ReportDailyTotal(tanggal, old.pemasukan(), old.pengeluaran() + item.getNominal()));
            }
        }
        return result;
    }

    private String determineStatus(double pemasukan, double pengeluaran, int jumlahTransaksi) {
        if (jumlahTransaksi <= 0) {
            return "Belum ada data";
        }
        if (pemasukan <= 0 && pengeluaran > 0) {
            return "Defisit";
        }
        if (pengeluaran > pemasukan) {
            return "Defisit";
        }
        if (pemasukan <= 0) {
            return "Belum stabil";
        }
        double ratio = pengeluaran / pemasukan;
        if (ratio >= 0.80) {
            return "Boros";
        }
        if (ratio >= 0.50) {
            return "Stabil";
        }
        return "Sehat";
    }
}
