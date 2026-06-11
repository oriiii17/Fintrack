package com.fintrack.model.dao;

import com.fintrack.config.DatabaseConfig;
import com.fintrack.model.entity.Anggaran;
import com.fintrack.model.entity.Kategori;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AnggaranDAO implements Manageable<Anggaran> {
    private static final String SELECT_JOIN = """
            SELECT a.id_anggaran, a.id_user, a.id_kategori AS anggaran_id_kategori, a.bulan, a.tahun, a.batas_nominal, a.created_at,
                   k.id_kategori, k.id_user AS kategori_id_user, k.nama_kategori, k.jenis AS kategori_jenis, k.ikon, k.warna, k.created_at AS kategori_created_at
            FROM anggaran a
            LEFT JOIN kategori k ON k.id_kategori = a.id_kategori
            """;

    @Override
    public void tambah(Anggaran anggaran) {
        String sql = "INSERT INTO anggaran(id_user, id_kategori, bulan, tahun, batas_nominal) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fill(ps, anggaran, false);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Insert anggaran gagal. affectedRows=" + affected);
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) anggaran.setId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menambah anggaran. Pastikan kategori, bulan, dan tahun belum duplikat.", e);
        }
    }

    @Override
    public Anggaran cariById(int id) {
        String sql = SELECT_JOIN + " WHERE a.id_anggaran=?";
        List<Anggaran> result = query(sql, id);
        return result.isEmpty() ? null : result.get(0);
    }

    @Override
    public List<Anggaran> getAll() {
        return query(SELECT_JOIN + " ORDER BY a.tahun DESC, a.bulan DESC");
    }

    public List<Anggaran> getByUserId(int userId) {
        return query(SELECT_JOIN + " WHERE a.id_user=? ORDER BY a.tahun DESC, a.bulan DESC, k.nama_kategori", userId);
    }

    public List<Anggaran> getByUserAndMonth(int userId, int bulan, int tahun) {
        return query(SELECT_JOIN + " WHERE a.id_user=? AND a.bulan=? AND a.tahun=? ORDER BY k.nama_kategori", userId, bulan, tahun);
    }

    @Override
    public void edit(Anggaran anggaran) {
        String sql = "UPDATE anggaran SET id_user=?, id_kategori=?, bulan=?, tahun=?, batas_nominal=? WHERE id_anggaran=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            fill(ps, anggaran, true);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Update anggaran gagal. affectedRows=" + affected + ", id=" + anggaran.getId());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal memperbarui anggaran.", e);
        }
    }

    @Override
    public void hapus(int id) {
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement("DELETE FROM anggaran WHERE id_anggaran=?")) {
            ps.setInt(1, id);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Delete anggaran gagal. affectedRows=" + affected + ", id=" + id);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menghapus anggaran.", e);
        }
    }

    private void fill(PreparedStatement ps, Anggaran anggaran, boolean includeId) throws SQLException {
        ps.setInt(1, anggaran.getIdUser());
        ps.setInt(2, anggaran.getIdKategori());
        ps.setInt(3, anggaran.getBulan());
        ps.setInt(4, anggaran.getTahun());
        ps.setDouble(5, anggaran.getBatasNominal());
        if (includeId) ps.setInt(6, anggaran.getId());
    }

    private List<Anggaran> query(String sql, Object... params) {
        List<Anggaran> list = new ArrayList<>();
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Kategori kategori = JdbcMapper.kategoriFromJoined(rs);
                    list.add(new Anggaran(
                            rs.getInt("id_anggaran"), rs.getInt("id_user"), rs.getInt("anggaran_id_kategori"), kategori,
                            rs.getInt("bulan"), rs.getInt("tahun"), rs.getDouble("batas_nominal"),
                            JdbcMapper.localDateTime(rs.getTimestamp("created_at"))
                    ));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mengambil anggaran.", e);
        }
    }
}
