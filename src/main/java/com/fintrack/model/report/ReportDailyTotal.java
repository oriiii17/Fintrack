package com.fintrack.model.report;

import java.time.LocalDate;

public record ReportDailyTotal(
        LocalDate tanggal,
        double pemasukan,
        double pengeluaran
) {
}
