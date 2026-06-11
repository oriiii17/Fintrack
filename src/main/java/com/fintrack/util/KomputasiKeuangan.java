package com.fintrack.util;

import com.fintrack.model.entity.Anggaran;
import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;
import com.fintrack.model.entity.Transaksi;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class KomputasiKeuangan {
    private KomputasiKeuangan() {
    }

    public static double hitungSaldoBerjalan(List<Transaksi> daftarTransaksi) {
        return new ArrayList<>(daftarTransaksi).stream().mapToDouble(Transaksi::hitungDampakSaldo).sum();
    }

    public static double hitungTotal(List<Transaksi> daftarTransaksi, JenisTransaksi jenis) {
        return daftarTransaksi.stream()
                .filter(t -> t.getJenis() == jenis)
                .mapToDouble(Transaksi::getNominal)
                .sum();
    }

    public static double hitungPersentasePenghematan(double pemasukan, double pengeluaran) {
        if (pemasukan <= 0) return 0;
        return Math.max(0, ((pemasukan - pengeluaran) / pemasukan) * 100.0);
    }

    public static double hitungRataRataHarian(List<Transaksi> daftarTransaksi, int jumlahHari) {
        if (jumlahHari <= 0) return 0;
        return daftarTransaksi.stream()
                .filter(t -> t.getJenis() == JenisTransaksi.PENGELUARAN)
                .mapToDouble(Transaksi::getNominal)
                .sum() / jumlahHari;
    }

    public static TreeMap<YearMonth, Double> agregasiPerBulan(List<Transaksi> daftarTransaksi) {
        TreeMap<YearMonth, Double> map = new TreeMap<>();
        for (Transaksi transaksi : daftarTransaksi) {
            YearMonth key = YearMonth.from(transaksi.getTanggal());
            map.merge(key, transaksi.hitungDampakSaldo(), Double::sum);
        }
        return map;
    }

    public static HashMap<String, Double> agregasiPengeluaranPerKategori(List<Transaksi> daftarTransaksi) {
        HashMap<String, Double> map = new HashMap<>();
        for (Transaksi transaksi : daftarTransaksi) {
            if (transaksi.getJenis() != JenisTransaksi.PENGELUARAN) continue;
            Kategori kategori = transaksi.getKategori();
            String key = kategori == null ? "Tanpa kategori" : kategori.getNamaKategori();
            map.merge(key, transaksi.getNominal(), Double::sum);
        }
        return map;
    }

    public static int hitungSkorFinansial(double pemasukan, double pengeluaran, List<Anggaran> anggaran, Map<Integer, Double> pemakaianAnggaran) {
        if (pemasukan <= 0 && pengeluaran <= 0) return 0;
        double savingRatio = pemasukan <= 0 ? 0 : Math.max(0, (pemasukan - pengeluaran) / pemasukan);
        double budgetScore = 1.0;
        if (anggaran != null && !anggaran.isEmpty()) {
            List<Double> ratios = anggaran.stream()
                    .map(a -> {
                        double used = pemakaianAnggaran.getOrDefault(a.getIdKategori(), 0.0);
                        if (a.getBatasNominal() <= 0) return 1.0;
                        return Math.min(2.0, used / a.getBatasNominal());
                    })
                    .collect(Collectors.toList());
            double avg = ratios.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            budgetScore = avg <= 1 ? 1 - (avg * 0.35) : Math.max(0, 0.55 - ((avg - 1) * 0.55));
        }
        int score = (int) Math.round((savingRatio * 65) + (budgetScore * 35));
        return Math.max(0, Math.min(100, score));
    }

    public static double totalPengeluaranBulanKategori(List<Transaksi> transaksi, int idKategori, int bulan, int tahun) {
        return transaksi.stream()
                .filter(t -> t.getJenis() == JenisTransaksi.PENGELUARAN)
                .filter(t -> t.getIdKategori() == idKategori)
                .filter(t -> t.getTanggal() != null && t.getTanggal().getMonthValue() == bulan && t.getTanggal().getYear() == tahun)
                .mapToDouble(Transaksi::getNominal)
                .sum();
    }

    public static List<Transaksi> transaksiTujuhHariTerakhir(List<Transaksi> transaksi) {
        LocalDate start = AppClock.today().minusDays(6);
        return transaksi.stream()
                .filter(t -> t.getTanggal() != null && !t.getTanggal().isBefore(start) && !t.getTanggal().isAfter(AppClock.today()))
                .toList();
    }
}
