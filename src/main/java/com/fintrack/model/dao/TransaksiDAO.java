package com.fintrack.model.dao;

import com.fintrack.config.DatabaseConfig;
import com.fintrack.model.entity.JenisTransaksi;
import com.fintrack.model.entity.Kategori;
import com.fintrack.model.entity.Transaksi;
import com.fintrack.model.entity.TransaksiPemasukan;
import com.fintrack.model.entity.TransaksiPengeluaran;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;

public class TransaksiDAO implements Manageable<Transaksi> {
    private static final Logger LOG = Logger.getLogger(TransaksiDAO.class.getName());
    private static final String SELECT_JOIN = """
            SELECT t.id_transaksi, t.id_user, t.id_kategori AS transaksi_id_kategori, t.jenis, t.nominal, t.tanggal, t.catatan, t.created_at,
                   k.id_kategori, k.id_user AS kategori_id_user, k.nama_kategori, k.jenis AS kategori_jenis, k.ikon, k.warna, k.created_at AS kategori_created_at
            FROM transaksi t
            LEFT JOIN kategori k ON k.id_kategori = t.id_kategori
            """;

    @Override
    public void tambah(Transaksi transaksi) {
        String sql = "INSERT INTO transaksi(id_user, id_kategori, jenis, nominal, tanggal, catatan) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            LOG.info(() -> "TX_INSERT begin | autoCommit=" + safeAutoCommit(connection)
                    + " | userId=" + transaksi.getIdUser()
                    + " | jenis=" + transaksi.getJenis()
                    + " | tanggal=" + transaksi.getTanggal()
                    + " | nominal=" + transaksi.getNominal());
            fill(ps, transaksi, false);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Insert transaksi gagal. affectedRows=" + affected);
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    transaksi.setId(keys.getInt(1));
                } else {
                    throw new SQLException("Insert transaksi tidak mengembalikan generated key.");
                }
            }
            if (!connection.getAutoCommit()) {
                connection.commit();
            }
            LOG.info(() -> "TX_INSERT ok | id=" + transaksi.getId());
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "TX_INSERT failed", e);
            throw new DataAccessException("Gagal menambah transaksi.", e);
        }
    }

    @Override
    public Transaksi cariById(int id) {
        String sql = SELECT_JOIN + " WHERE t.id_transaksi=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mencari transaksi.", e);
        }
    }

    @Override
    public List<Transaksi> getAll() {
        return query(SELECT_JOIN + " ORDER BY t.tanggal DESC, t.id_transaksi DESC");
    }

    public List<Transaksi> getByUserId(int userId) {
        String sql = SELECT_JOIN + " WHERE t.id_user=? ORDER BY t.tanggal DESC, t.id_transaksi DESC";
        return query(sql, userId);
    }

    public List<Transaksi> getByUserAndMonth(int userId, int bulan, int tahun) {
        LocalDate start = LocalDate.of(tahun, bulan, 1);
        LocalDate endExclusive = start.plusMonths(1);
        String sql = SELECT_JOIN + """
                WHERE t.id_user=?
                  AND t.tanggal >= ?
                  AND t.tanggal < ?
                ORDER BY t.tanggal DESC, t.id_transaksi DESC
                """;
        return query(sql, userId, Date.valueOf(start), Date.valueOf(endExclusive));
    }

    public TreeMap<LocalDate, Double> getExpenseTotalsByDate(int userId, LocalDate start, LocalDate end) {
        String sql = """
                SELECT t.tanggal, COALESCE(SUM(t.nominal), 0) AS total
                FROM transaksi t
                WHERE t.id_user = ?
                  AND t.jenis = 'pengeluaran'
                  AND t.tanggal >= ?
                  AND t.tanggal <= ?
                GROUP BY t.tanggal
                ORDER BY t.tanggal
                """;
        TreeMap<LocalDate, Double> result = new TreeMap<>();
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(start));
            ps.setDate(3, Date.valueOf(end));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getDate("tanggal").toLocalDate(), rs.getDouble("total"));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mengambil agregasi pengeluaran harian.", e);
        }
    }

    public List<Transaksi> filter(int userId, JenisTransaksi jenis, Integer idKategori, LocalDate dari, LocalDate sampai, String keyword) {
        StringBuilder sql = new StringBuilder(SELECT_JOIN + " WHERE t.id_user=?");
        List<Object> params = new ArrayList<>();
        params.add(userId);
        if (jenis != null) {
            sql.append(" AND t.jenis=?");
            params.add(jenis.dbValue());
        }
        if (idKategori != null) {
            sql.append(" AND t.id_kategori=?");
            params.add(idKategori);
        }
        if (dari != null) {
            sql.append(" AND t.tanggal>=?");
            params.add(Date.valueOf(dari));
        }
        if (sampai != null) {
            sql.append(" AND t.tanggal<=?");
            params.add(Date.valueOf(sampai));
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(t.catatan) LIKE ? OR LOWER(k.nama_kategori) LIKE ?)");
            params.add("%" + keyword.toLowerCase() + "%");
            params.add("%" + keyword.toLowerCase() + "%");
        }
        sql.append(" ORDER BY t.tanggal DESC, t.id_transaksi DESC");
        return query(sql.toString(), params.toArray());
    }

    @Override
    public void edit(Transaksi transaksi) {
        String sql = "UPDATE transaksi SET id_user=?, id_kategori=?, jenis=?, nominal=?, tanggal=?, catatan=? WHERE id_transaksi=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            fill(ps, transaksi, true);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Update transaksi gagal. affectedRows=" + affected + ", id=" + transaksi.getId());
            }
            if (!connection.getAutoCommit()) {
                connection.commit();
            }
            LOG.info(() -> "TX_UPDATE ok | id=" + transaksi.getId() + " | affectedRows=" + affected);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "TX_UPDATE failed", e);
            throw new DataAccessException("Gagal memperbarui transaksi.", e);
        }
    }

    @Override
    public void hapus(int id) {
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement("DELETE FROM transaksi WHERE id_transaksi=?")) {
            ps.setInt(1, id);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Delete transaksi gagal. affectedRows=" + affected + ", id=" + id);
            }
            if (!connection.getAutoCommit()) {
                connection.commit();
            }
            LOG.info(() -> "TX_DELETE ok | id=" + id + " | affectedRows=" + affected);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "TX_DELETE failed", e);
            throw new DataAccessException("Gagal menghapus transaksi.", e);
        }
    }

    private void fill(PreparedStatement ps, Transaksi transaksi, boolean includeId) throws SQLException {
        ps.setInt(1, transaksi.getIdUser());
        ps.setInt(2, transaksi.getIdKategori());
        ps.setString(3, transaksi.getJenis().dbValue());
        ps.setDouble(4, transaksi.getNominal());
        ps.setDate(5, Date.valueOf(transaksi.getTanggal()));
        ps.setString(6, transaksi.getCatatan());
        if (includeId) ps.setInt(7, transaksi.getId());
    }

    private List<Transaksi> query(String sql, Object... params) {
        List<Transaksi> list = new ArrayList<>();
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mengambil transaksi.", e);
        }
    }

    private void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }

    private Transaksi map(ResultSet rs) throws SQLException {
        Kategori kategori = JdbcMapper.kategoriFromJoined(rs);
        JenisTransaksi jenis = JenisTransaksi.fromDb(rs.getString("jenis"));
        int idKategori = rs.getInt("transaksi_id_kategori");
        if (jenis == JenisTransaksi.PEMASUKAN) {
            return new TransaksiPemasukan(
                    rs.getInt("id_transaksi"), rs.getInt("id_user"), rs.getDouble("nominal"),
                    JdbcMapper.localDate(rs.getDate("tanggal")), rs.getString("catatan"), idKategori, kategori,
                    JdbcMapper.localDateTime(rs.getTimestamp("created_at"))
            );
        }
        return new TransaksiPengeluaran(
                rs.getInt("id_transaksi"), rs.getInt("id_user"), rs.getDouble("nominal"),
                JdbcMapper.localDate(rs.getDate("tanggal")), rs.getString("catatan"), idKategori, kategori,
                JdbcMapper.localDateTime(rs.getTimestamp("created_at"))
        );
    }

    private static String safeAutoCommit(Connection connection) {
        try {
            return String.valueOf(connection.getAutoCommit());
        } catch (SQLException e) {
            return "unknown";
        }
    }
}
