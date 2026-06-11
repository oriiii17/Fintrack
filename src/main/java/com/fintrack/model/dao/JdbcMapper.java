package com.fintrack.model.dao;

import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

final class JdbcMapper {
    private JdbcMapper() {
    }

    static LocalDateTime localDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    static LocalDate localDate(Date date) {
        return date == null ? null : date.toLocalDate();
    }

    static Kategori kategoriFromJoined(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_kategori");
        if (rs.wasNull() || id == 0) return null;
        return new Kategori(
                id,
                rs.getInt("kategori_id_user"),
                rs.getString("nama_kategori"),
                JenisTransaksi.fromDb(rs.getString("kategori_jenis")),
                rs.getString("ikon"),
                rs.getString("warna"),
                localDateTime(rs.getTimestamp("kategori_created_at"))
        );
    }
}
