package com.fintrack.model.report;

import com.fintrack.model.entity.JenisTransaksi;

public record ReportCategorySummary(
        String namaKategori,
        JenisTransaksi jenis,
        double total,
        double persentase
) {
}
