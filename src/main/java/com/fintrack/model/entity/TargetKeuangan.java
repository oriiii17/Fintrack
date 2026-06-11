package com.fintrack.model.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.fintrack.util.AppClock;
import java.time.temporal.ChronoUnit;

public class TargetKeuangan extends BaseEntity {
    private int idUser;
    private Integer idKategori;
    private Kategori kategori;
    private String judulTarget;
    private double targetNominal;
    private double nominalSaatIni;
    private LocalDate tanggalTarget;

    public TargetKeuangan() {
    }

    public TargetKeuangan(int id, int idUser, Integer idKategori, Kategori kategori, String judulTarget, double targetNominal, double nominalSaatIni, LocalDate tanggalTarget, LocalDateTime createdAt) {
        super(id, createdAt);
        this.idUser = idUser;
        this.idKategori = idKategori;
        this.kategori = kategori;
        this.judulTarget = judulTarget;
        this.targetNominal = targetNominal;
        this.nominalSaatIni = nominalSaatIni;
        this.tanggalTarget = tanggalTarget;
    }

    public double progress() {
        if (targetNominal <= 0) return 0;
        return Math.min(1.0, nominalSaatIni / targetNominal);
    }

    public double sisaNominal() {
        return Math.max(0, targetNominal - nominalSaatIni);
    }

    public String estimasiStatus() {
        if (progress() >= 1.0) return "Tercapai";
        if (tanggalTarget == null) return "Belum ada tanggal target";
        long days = ChronoUnit.DAYS.between(AppClock.today(), tanggalTarget);
        if (days < 0) return "Lewat target";
        return days + " hari lagi";
    }

    @Override
    public String getInfo() {
        return judulTarget + " " + Math.round(progress() * 100) + "%";
    }

    public int getIdUser() { return idUser; }
    public void setIdUser(int idUser) { this.idUser = idUser; }
    public Integer getIdKategori() { return idKategori; }
    public void setIdKategori(Integer idKategori) { this.idKategori = idKategori; }
    public Kategori getKategori() { return kategori; }
    public void setKategori(Kategori kategori) { this.kategori = kategori; }
    public String getJudulTarget() { return judulTarget; }
    public void setJudulTarget(String judulTarget) { this.judulTarget = judulTarget; }
    public double getTargetNominal() { return targetNominal; }
    public void setTargetNominal(double targetNominal) { this.targetNominal = targetNominal; }
    public double getNominalSaatIni() { return nominalSaatIni; }
    public void setNominalSaatIni(double nominalSaatIni) { this.nominalSaatIni = nominalSaatIni; }
    public LocalDate getTanggalTarget() { return tanggalTarget; }
    public void setTanggalTarget(LocalDate tanggalTarget) { this.tanggalTarget = tanggalTarget; }
}
