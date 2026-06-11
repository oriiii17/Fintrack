package com.fintrack.model.entity;

public enum StatusAnggaran {
    AMAN(1, "Aman"),
    STABIL(2, "Stabil"),
    HAMPIR_HABIS(3, "Hampir Habis"),
    TERLAMPAUI(4, "Terlampaui");

    private final int priority;
    private final String label;

    StatusAnggaran(int priority, String label) {
        this.priority = priority;
        this.label = label;
    }

    public int priority() { return priority; }
    public String label() { return label; }

    @Override
    public String toString() { return label; }
}
