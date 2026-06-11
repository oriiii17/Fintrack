package com.fintrack.model.dao;

import com.fintrack.config.DatabaseConfig;
import com.fintrack.model.entity.Kategori;
import com.fintrack.model.entity.TargetKeuangan;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class TargetKeuanganDAO implements Manageable<TargetKeuangan> {
    private static final String SELECT_JOIN = """
            SELECT g.id_goals, g.id_user, g.id_kategori AS goals_id_kategori, g.judul_target, g.target_nominal, g.nominal_saat_ini, g.tanggal_target, g.created_at,
                   k.id_kategori, k.id_user AS kategori_id_user, k.nama_kategori, k.jenis AS kategori_jenis, k.ikon, k.warna, k.created_at AS kategori_created_at
            FROM goals g
            LEFT JOIN kategori k ON k.id_kategori = g.id_kategori
            """;

    @Override
    public void tambah(TargetKeuangan goal) {
        String sql = "INSERT INTO goals(id_user, id_kategori, judul_target, target_nominal, nominal_saat_ini, tanggal_target) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fill(ps, goal, false);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Insert target gagal. affectedRows=" + affected);
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) goal.setId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menambah target.", e);
        }
    }

    @Override
    public TargetKeuangan cariById(int id) {
        List<TargetKeuangan> result = query(SELECT_JOIN + " WHERE g.id_goals=?", id);
        return result.isEmpty() ? null : result.get(0);
    }

    @Override
    public List<TargetKeuangan> getAll() {
        return query(SELECT_JOIN + " ORDER BY g.created_at DESC");
    }

    public List<TargetKeuangan> getByUserId(int userId) {
        return query(SELECT_JOIN + " WHERE g.id_user=? ORDER BY g.created_at DESC", userId);
    }

    @Override
    public void edit(TargetKeuangan goal) {
        String sql = "UPDATE goals SET id_user=?, id_kategori=?, judul_target=?, target_nominal=?, nominal_saat_ini=?, tanggal_target=? WHERE id_goals=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            fill(ps, goal, true);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Update target gagal. affectedRows=" + affected + ", id=" + goal.getId());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal memperbarui target.", e);
        }
    }

    @Override
    public void hapus(int id) {
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement("DELETE FROM goals WHERE id_goals=?")) {
            ps.setInt(1, id);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Delete target gagal. affectedRows=" + affected + ", id=" + id);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menghapus target.", e);
        }
    }

    private void fill(PreparedStatement ps, TargetKeuangan goal, boolean includeId) throws SQLException {
        ps.setInt(1, goal.getIdUser());
        if (goal.getIdKategori() == null) ps.setNull(2, java.sql.Types.INTEGER); else ps.setInt(2, goal.getIdKategori());
        ps.setString(3, goal.getJudulTarget());
        ps.setDouble(4, goal.getTargetNominal());
        ps.setDouble(5, goal.getNominalSaatIni());
        if (goal.getTanggalTarget() == null) ps.setNull(6, java.sql.Types.DATE); else ps.setDate(6, Date.valueOf(goal.getTanggalTarget()));
        if (includeId) ps.setInt(7, goal.getId());
    }

    private List<TargetKeuangan> query(String sql, Object... params) {
        List<TargetKeuangan> list = new ArrayList<>();
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Kategori kategori = JdbcMapper.kategoriFromJoined(rs);
                    int idKategoriInt = rs.getInt("goals_id_kategori");
                    Integer idKategori = rs.wasNull() ? null : idKategoriInt;
                    list.add(new TargetKeuangan(
                            rs.getInt("id_goals"), rs.getInt("id_user"), idKategori, kategori,
                            rs.getString("judul_target"), rs.getDouble("target_nominal"), rs.getDouble("nominal_saat_ini"),
                            JdbcMapper.localDate(rs.getDate("tanggal_target")),
                            JdbcMapper.localDateTime(rs.getTimestamp("created_at"))
                    ));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mengambil target.", e);
        }
    }
}
