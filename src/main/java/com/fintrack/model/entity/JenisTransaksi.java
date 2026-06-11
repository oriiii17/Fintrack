package com.fintrack.model.entity;

public enum JenisTransaksi {
    PEMASUKAN("pemasukan", "Pemasukan"),
    PENGELUARAN("pengeluaran", "Pengeluaran");

    private final String dbValue;
    private final String label;

    JenisTransaksi(String dbValue, String label) {
        this.dbValue = dbValue;
        this.label = label;
    }

    public String dbValue() {
        return dbValue;
    }

    public String label() {
        return label;
    }

    public static JenisTransaksi fromDb(String value) {
        if (value == null) {
            return PENGELUARAN;
        }
        for (JenisTransaksi jenis : values()) {
            if (jenis.dbValue.equalsIgnoreCase(value) || jenis.name().equalsIgnoreCase(value)) {
                return jenis;
            }
        }
        return PENGELUARAN;
    }

    @Override
    public String toString() {
        return label;
    }
}
