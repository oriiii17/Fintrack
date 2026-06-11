package com.fintrack.model.dao;

import com.fintrack.config.DatabaseConfig;
import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class KategoriDAO implements Manageable<Kategori> {
    public record CategoryUsage(int transaksiCount, int anggaranCount, int targetCount) {
        public boolean hasUsage() {
            return transaksiCount > 0 || anggaranCount > 0 || targetCount > 0;
        }
    }

    public record DeleteCascadeResult(
            int transactionsReassigned,
            int budgetsDeleted,
            int targetsDetached,
            String fallbackCategoryName
    ) {}

    @Override
    public void tambah(Kategori kategori) {
        String sql = "INSERT INTO kategori(id_user, nama_kategori, jenis, ikon, warna) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fill(ps, kategori, false);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Insert kategori gagal. affectedRows=" + affected);
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) kategori.setId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menambah kategori.", e);
        }
    }

    @Override
    public Kategori cariById(int id) {
        String sql = "SELECT * FROM kategori WHERE id_kategori=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mencari kategori.", e);
        }
    }

    @Override
    public List<Kategori> getAll() {
        List<Kategori> list = new ArrayList<>();
        String sql = "SELECT * FROM kategori ORDER BY nama_kategori";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mengambil kategori.", e);
        }
    }

    public List<Kategori> getByUserId(int userId) {
        List<Kategori> list = new ArrayList<>();
        String sql = "SELECT * FROM kategori WHERE id_user=? ORDER BY jenis, nama_kategori";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mengambil kategori user.", e);
        }
    }

    public List<Kategori> getByUserAndJenis(int userId, JenisTransaksi jenis) {
        List<Kategori> list = new ArrayList<>();
        String sql = "SELECT * FROM kategori WHERE id_user=? AND jenis=? ORDER BY nama_kategori";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, jenis.dbValue());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mengambil kategori berdasarkan jenis.", e);
        }
    }

    @Override
    public void edit(Kategori kategori) {
        String sql = "UPDATE kategori SET id_user=?, nama_kategori=?, jenis=?, ikon=?, warna=? WHERE id_kategori=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            fill(ps, kategori, true);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Update kategori gagal. affectedRows=" + affected + ", id=" + kategori.getId());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal memperbarui kategori.", e);
        }
    }

    @Override
    public void hapus(int id) {
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement("DELETE FROM kategori WHERE id_kategori=?")) {
            ps.setInt(1, id);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Delete kategori gagal. affectedRows=" + affected + ", id=" + id);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menghapus kategori. Pastikan kategori belum dipakai transaksi/anggaran.", e);
        }
    }

    public CategoryUsage usage(int userId, int categoryId) {
        try (Connection connection = DatabaseConfig.getConnection()) {
            return new CategoryUsage(
                    count(connection, "transaksi", userId, categoryId),
                    count(connection, "anggaran", userId, categoryId),
                    count(connection, "goals", userId, categoryId)
            );
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menghitung pemakaian kategori.", e);
        }
    }

    public DeleteCascadeResult hapusDenganPenyesuaian(Kategori kategori) {
        if (kategori == null) {
            throw new DataAccessException("Kategori tidak boleh kosong.");
        }

        String fallbackName = fallbackNameFor(kategori);
        try (Connection connection = DatabaseConfig.getConnection()) {
            boolean oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                Kategori latest = findKategoriForUpdate(connection, kategori.getId(), kategori.getIdUser());
                if (latest == null) {
                    throw new SQLException("Kategori tidak ditemukan atau bukan milik user aktif.");
                }

                int fallbackId = findOrCreateFallback(connection, latest.getIdUser(), latest.getJenis(), fallbackName);
                int movedTransactions = update(connection,
                        "UPDATE transaksi SET id_kategori=? WHERE id_user=? AND id_kategori=?",
                        fallbackId, latest.getIdUser(), latest.getId());
                int deletedBudgets = update(connection,
                        "DELETE FROM anggaran WHERE id_user=? AND id_kategori=?",
                        latest.getIdUser(), latest.getId());
                int detachedTargets = update(connection,
                        "UPDATE goals SET id_kategori=NULL WHERE id_user=? AND id_kategori=?",
                        latest.getIdUser(), latest.getId());
                int deletedCategory = update(connection,
                        "DELETE FROM kategori WHERE id_user=? AND id_kategori=?",
                        latest.getIdUser(), latest.getId());
                if (deletedCategory != 1) {
                    throw new SQLException("Delete kategori gagal. affectedRows=" + deletedCategory + ", id=" + latest.getId());
                }

                connection.commit();
                connection.setAutoCommit(oldAutoCommit);
                return new DeleteCascadeResult(movedTransactions, deletedBudgets, detachedTargets, fallbackName);
            } catch (Exception e) {
                try {
                    connection.rollback();
                } catch (SQLException ignored) {
                    // rollback failure should not hide the original problem
                }
                try {
                    connection.setAutoCommit(oldAutoCommit);
                } catch (SQLException ignored) {
                    // ignore
                }
                if (e instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                if (e instanceof SQLException sqlException) {
                    throw new DataAccessException("Gagal menghapus kategori dengan penyesuaian data.", sqlException);
                }
                throw new DataAccessException("Gagal menghapus kategori dengan penyesuaian data.", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menghapus kategori dengan penyesuaian data.", e);
        }
    }

    private String fallbackNameFor(Kategori kategori) {
        String currentName = kategori.getNamaKategori() == null ? "" : kategori.getNamaKategori().trim();
        if ("Lainnya".equalsIgnoreCase(currentName)) {
            return kategori.getJenis() == JenisTransaksi.PEMASUKAN ? "Pemasukan Lain" : "Pengeluaran Lain";
        }
        return "Lainnya";
    }

    private Kategori findKategoriForUpdate(Connection connection, int categoryId, int userId) throws SQLException {
        String sql = "SELECT * FROM kategori WHERE id_kategori=? AND id_user=? FOR UPDATE";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    private int findOrCreateFallback(Connection connection, int userId, JenisTransaksi jenis, String fallbackName) throws SQLException {
        String select = "SELECT id_kategori FROM kategori WHERE id_user=? AND jenis=? AND nama_kategori=?";
        try (PreparedStatement ps = connection.prepareStatement(select)) {
            ps.setInt(1, userId);
            ps.setString(2, jenis.dbValue());
            ps.setString(3, fallbackName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        String insert = "INSERT INTO kategori(id_user, nama_kategori, jenis, ikon, warna) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, fallbackName);
            ps.setString(3, jenis.dbValue());
            ps.setString(4, "category");
            ps.setString(5, "#64748B");
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Insert kategori fallback gagal. affectedRows=" + affected);
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Kategori fallback tidak mengembalikan generated key.");
    }

    private int count(Connection connection, String table, int userId, int categoryId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + table + " WHERE id_user=? AND id_kategori=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int update(Connection connection, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            return ps.executeUpdate();
        }
    }

    private void fill(PreparedStatement ps, Kategori kategori, boolean includeId) throws SQLException {
        ps.setInt(1, kategori.getIdUser());
        ps.setString(2, kategori.getNamaKategori());
        ps.setString(3, kategori.getJenis().dbValue());
        ps.setString(4, kategori.getIkon());
        ps.setString(5, kategori.getWarna());
        if (includeId) ps.setInt(6, kategori.getId());
    }

    private Kategori map(ResultSet rs) throws SQLException {
        return new Kategori(
                rs.getInt("id_kategori"),
                rs.getInt("id_user"),
                rs.getString("nama_kategori"),
                JenisTransaksi.fromDb(rs.getString("jenis")),
                rs.getString("ikon"),
                rs.getString("warna"),
                JdbcMapper.localDateTime(rs.getTimestamp("created_at"))
        );
    }
}
