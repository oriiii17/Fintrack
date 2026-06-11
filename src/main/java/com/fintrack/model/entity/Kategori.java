package com.fintrack.model.entity;

import java.time.LocalDateTime;
import java.util.Objects;

public class Kategori extends BaseEntity {
    private int idUser;
    private String namaKategori;
    private JenisTransaksi jenis;
    private String ikon;
    private String warna;

    public Kategori() {
    }

    public Kategori(int id, int idUser, String namaKategori, JenisTransaksi jenis, String ikon, String warna, LocalDateTime createdAt) {
        super(id, createdAt);
        this.idUser = idUser;
        this.namaKategori = namaKategori;
        this.jenis = jenis;
        this.ikon = ikon;
        this.warna = warna;
    }

    @Override
    public String getInfo() {
        return namaKategori + " - " + (jenis == null ? "" : jenis.label());
    }

    @Override
    public String toString() {
        return namaKategori == null ? "Kategori" : namaKategori;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Kategori other)) return false;
        return getId() == other.getId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    public int getIdUser() { return idUser; }
    public void setIdUser(int idUser) { this.idUser = idUser; }
    public String getNamaKategori() { return namaKategori; }
    public void setNamaKategori(String namaKategori) { this.namaKategori = namaKategori; }
    public JenisTransaksi getJenis() { return jenis; }
    public void setJenis(JenisTransaksi jenis) { this.jenis = jenis; }
    public String getIkon() { return ikon; }
    public void setIkon(String ikon) { this.ikon = ikon; }
    public String getWarna() { return warna; }
    public void setWarna(String warna) { this.warna = warna; }
}
