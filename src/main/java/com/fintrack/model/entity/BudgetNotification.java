package com.fintrack.model.entity;

public class BudgetNotification implements Comparable<BudgetNotification> {
    private final Anggaran anggaran;
    private final double terpakai;
    private final StatusAnggaran status;

    public BudgetNotification(Anggaran anggaran, double terpakai) {
        this.anggaran = anggaran;
        this.terpakai = terpakai;
        this.status = anggaran.getStatus(terpakai);
    }

    @Override
    public int compareTo(BudgetNotification other) {
        return Integer.compare(other.status.priority(), this.status.priority());
    }

    public String message() {
        String kategori = anggaran.getKategori() == null ? "Kategori" : anggaran.getKategori().getNamaKategori();
        return kategori + " - " + status.label() + " (" + Math.round(anggaran.hitungPersentase(terpakai)) + "%)";
    }

    public Anggaran getAnggaran() { return anggaran; }
    public double getTerpakai() { return terpakai; }
    public StatusAnggaran getStatus() { return status; }
}
