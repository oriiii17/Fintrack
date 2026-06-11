package com.fintrack.model.entity;

import java.time.LocalDateTime;

public class Insight extends BaseEntity {
    private int idUser;
    private String judul;
    private String deskripsi;
    private String kategoriInsight;
    private String prioritas;

    public Insight() {
    }

    public Insight(int id, int idUser, String judul, String deskripsi, String kategoriInsight, String prioritas, LocalDateTime createdAt) {
        super(id, createdAt);
        this.idUser = idUser;
        this.judul = judul;
        this.deskripsi = deskripsi;
        this.kategoriInsight = kategoriInsight;
        this.prioritas = prioritas;
    }

    @Override
    public String getInfo() {
        return judul + " - " + prioritas;
    }

    public int getIdUser() { return idUser; }
    public void setIdUser(int idUser) { this.idUser = idUser; }
    public String getJudul() { return judul; }
    public void setJudul(String judul) { this.judul = judul; }
    public String getDeskripsi() { return deskripsi; }
    public void setDeskripsi(String deskripsi) { this.deskripsi = deskripsi; }
    public String getKategoriInsight() { return kategoriInsight; }
    public void setKategoriInsight(String kategoriInsight) { this.kategoriInsight = kategoriInsight; }
    public String getPrioritas() { return prioritas; }
    public void setPrioritas(String prioritas) { this.prioritas = prioritas; }
}
