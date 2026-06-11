package com.fintrack.model.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.fintrack.util.AppClock;

public abstract class Transaksi extends BaseEntity {
    private int idUser;
    private double nominal;
    private LocalDate tanggal;
    private String catatan;
    private int idKategori;
    private Kategori kategori;

    protected Transaksi() {
        this.tanggal = AppClock.today();
    }

    protected Transaksi(int id, int idUser, double nominal, LocalDate tanggal, String catatan, int idKategori, Kategori kategori, LocalDateTime createdAt) {
        super(id, createdAt);
        this.idUser = idUser;
        this.nominal = nominal;
        this.tanggal = tanggal;
        this.catatan = catatan;
        this.idKategori = idKategori;
        this.kategori = kategori;
    }

    public abstract double hitungDampakSaldo();
    public abstract JenisTransaksi getJenis();

    @Override
    public String getInfo() {
        String namaKategori = kategori == null ? "Tanpa kategori" : kategori.getNamaKategori();
        return getJenis().label() + " " + namaKategori + " sebesar " + nominal;
    }

    public int getIdUser() { return idUser; }
    public void setIdUser(int idUser) { this.idUser = idUser; }
    public double getNominal() { return nominal; }
    public void setNominal(double nominal) { this.nominal = nominal; }
    public LocalDate getTanggal() { return tanggal; }
    public void setTanggal(LocalDate tanggal) { this.tanggal = tanggal; }
    public String getCatatan() { return catatan == null ? "" : catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public int getIdKategori() { return idKategori; }
    public void setIdKategori(int idKategori) { this.idKategori = idKategori; }
    public Kategori getKategori() { return kategori; }
    public void setKategori(Kategori kategori) { this.kategori = kategori; }
}
