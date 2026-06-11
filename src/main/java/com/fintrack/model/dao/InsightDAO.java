package com.fintrack.model.dao;

import com.fintrack.config.DatabaseConfig;
import com.fintrack.model.entity.Insight;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class InsightDAO implements Manageable<Insight> {
    @Override
    public void tambah(Insight insight) {
        try (Connection connection = DatabaseConfig.getConnection()) {
            tambah(connection, insight);
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menambah insight.", e);
        }
    }

    public void tambah(Connection connection, Insight insight) {
        String sql = "INSERT INTO insight(id_user, judul, deskripsi, kategori_insight, prioritas) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fill(ps, insight, false);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Insert insight gagal. affectedRows=" + affected);
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    insight.setId(keys.getInt(1));
                } else {
                    throw new SQLException("Insert insight tidak mengembalikan generated key.");
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menambah insight.", e);
        }
    }

    @Override
    public Insight cariById(int id) {
        String sql = "SELECT * FROM insight WHERE id_insight=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mencari insight.", e);
        }
    }

    @Override
    public List<Insight> getAll() {
        return query("SELECT * FROM insight ORDER BY created_at DESC");
    }

    public List<Insight> getByUserId(int userId) {
        return query("SELECT * FROM insight WHERE id_user=? ORDER BY FIELD(prioritas,'TINGGI','SEDANG','RENDAH'), created_at DESC", userId);
    }

    @Override
    public void edit(Insight insight) {
        String sql = "UPDATE insight SET id_user=?, judul=?, deskripsi=?, kategori_insight=?, prioritas=? WHERE id_insight=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            fill(ps, insight, true);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Update insight gagal. affectedRows=" + affected + ", id=" + insight.getId());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal memperbarui insight.", e);
        }
    }

    public void deleteByUserId(int userId) {
        try (Connection connection = DatabaseConfig.getConnection()) {
            deleteByUserId(connection, userId);
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menghapus insight user.", e);
        }
    }

    public void deleteByUserId(Connection connection, int userId) {
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM insight WHERE id_user=?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menghapus insight user.", e);
        }
    }

    @Override
    public void hapus(int id) {
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement("DELETE FROM insight WHERE id_insight=?")) {
            ps.setInt(1, id);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Delete insight gagal. affectedRows=" + affected + ", id=" + id);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menghapus insight.", e);
        }
    }

    private List<Insight> query(String sql, Object... params) {
        List<Insight> list = new ArrayList<>();
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mengambil insight.", e);
        }
    }

    private void fill(PreparedStatement ps, Insight insight, boolean includeId) throws SQLException {
        ps.setInt(1, insight.getIdUser());
        ps.setString(2, insight.getJudul());
        ps.setString(3, insight.getDeskripsi());
        ps.setString(4, insight.getKategoriInsight());
        ps.setString(5, insight.getPrioritas());
        if (includeId) ps.setInt(6, insight.getId());
    }

    private Insight map(ResultSet rs) throws SQLException {
        return new Insight(
                rs.getInt("id_insight"),
                rs.getInt("id_user"),
                rs.getString("judul"),
                rs.getString("deskripsi"),
                rs.getString("kategori_insight"),
                rs.getString("prioritas"),
                JdbcMapper.localDateTime(rs.getTimestamp("created_at"))
        );
    }
}
