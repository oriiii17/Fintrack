package com.fintrack.model.entity;

import java.time.LocalDateTime;

public class Anggaran extends BaseEntity {
    private int idUser;
    private int idKategori;
    private Kategori kategori;
    private int bulan;
    private int tahun;
    private double batasNominal;

    public Anggaran() {
    }

    public Anggaran(int id, int idUser, int idKategori, Kategori kategori, int bulan, int tahun, double batasNominal, LocalDateTime createdAt) {
        super(id, createdAt);
        this.idUser = idUser;
        this.idKategori = idKategori;
        this.kategori = kategori;
        this.bulan = bulan;
        this.tahun = tahun;
        this.batasNominal = batasNominal;
    }

    public double hitungPersentase(double totalTerpakai) {
        if (batasNominal <= 0) return 0;
        return Math.min(999, (totalTerpakai / batasNominal) * 100.0);
    }

    public StatusAnggaran getStatus(double totalTerpakai) {
        double persen = hitungPersentase(totalTerpakai);
        if (persen >= 100) return StatusAnggaran.TERLAMPAUI;
        if (persen >= 80) return StatusAnggaran.HAMPIR_HABIS;
        if (persen >= 50) return StatusAnggaran.STABIL;
        return StatusAnggaran.AMAN;
    }

    @Override
    public String getInfo() {
        String kategoriName = kategori == null ? "Kategori" : kategori.getNamaKategori();
        return kategoriName + " " + bulan + "/" + tahun + " batas " + batasNominal;
    }

    public int getIdUser() { return idUser; }
    public void setIdUser(int idUser) { this.idUser = idUser; }
    public int getIdKategori() { return idKategori; }
    public void setIdKategori(int idKategori) { this.idKategori = idKategori; }
    public Kategori getKategori() { return kategori; }
    public void setKategori(Kategori kategori) { this.kategori = kategori; }
    public int getBulan() { return bulan; }
    public void setBulan(int bulan) { this.bulan = bulan; }
    public int getTahun() { return tahun; }
    public void setTahun(int tahun) { this.tahun = tahun; }
    public double getBatasNominal() { return batasNominal; }
    public void setBatasNominal(double batasNominal) { this.batasNominal = batasNominal; }
}
