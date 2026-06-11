package com.fintrack.model.dao;

import com.fintrack.config.DatabaseConfig;
import com.fintrack.model.entity.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UserDAO implements Manageable<User> {
    @Override
    public void tambah(User user) {
        String sql = "INSERT INTO users(username, pin, nama, email, initials, foto_profil, tema, tour_seen) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPin());
            ps.setString(3, user.getNama());
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getInitials());
            ps.setString(6, user.getFotoProfil());
            ps.setString(7, user.getTema());
            ps.setBoolean(8, user.isTourSeen());
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Insert user gagal. affectedRows=" + affected);
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) user.setId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menambah user.", e);
        }
    }

    @Override
    public User cariById(int id) {
        String sql = "SELECT * FROM users WHERE id_user = ?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mencari user.", e);
        }
    }

    public User findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mencari username.", e);
        }
    }

    public boolean usernameExists(String username) {
        return findByUsername(username) != null;
    }

    @Override
    public List<User> getAll() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY nama";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) users.add(map(rs));
            return users;
        } catch (SQLException e) {
            throw new DataAccessException("Gagal mengambil daftar user.", e);
        }
    }

    @Override
    public void edit(User user) {
        String sql = "UPDATE users SET username=?, pin=?, nama=?, email=?, initials=?, foto_profil=?, tema=?, tour_seen=? WHERE id_user=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPin());
            ps.setString(3, user.getNama());
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getInitials());
            ps.setString(6, user.getFotoProfil());
            ps.setString(7, user.getTema());
            ps.setBoolean(8, user.isTourSeen());
            ps.setInt(9, user.getId());
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Update user gagal. affectedRows=" + affected + ", userId=" + user.getId());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal memperbarui user.", e);
        }
    }

    public void updateTheme(int userId, String theme) {
        String sql = "UPDATE users SET tema=? WHERE id_user=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, theme);
            ps.setInt(2, userId);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Update tema gagal. affectedRows=" + affected + ", userId=" + userId);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menyimpan tema.", e);
        }
    }

    public void updateProfilePhoto(int userId, String fotoProfil) {
        String sql = "UPDATE users SET foto_profil=? WHERE id_user=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, fotoProfil);
            ps.setInt(2, userId);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Update foto profil gagal. affectedRows=" + affected + ", userId=" + userId);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menyimpan foto profil.", e);
        }
    }

    public void updateTourSeen(int userId, boolean tourSeen) {
        String sql = "UPDATE users SET tour_seen=? WHERE id_user=?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setBoolean(1, tourSeen);
            ps.setInt(2, userId);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Update status tour gagal. affectedRows=" + affected + ", userId=" + userId);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menyimpan status product tour.", e);
        }
    }

    @Override
    public void hapus(int id) {
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement ps = connection.prepareStatement("DELETE FROM users WHERE id_user=?")) {
            ps.setInt(1, id);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Delete user gagal. affectedRows=" + affected + ", userId=" + id);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal menghapus user.", e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        boolean tourSeen = false;
        try {
            tourSeen = rs.getBoolean("tour_seen");
        } catch (SQLException ignored) {
            // DB lama sebelum migrasi akan otomatis dimigrasi, guard ini hanya hardening.
        }
        return new User(
                rs.getInt("id_user"),
                rs.getString("username"),
                rs.getString("pin"),
                rs.getString("nama"),
                rs.getString("email"),
                rs.getString("initials"),
                rs.getString("foto_profil"),
                rs.getString("tema"),
                tourSeen,
                JdbcMapper.localDateTime(rs.getTimestamp("created_at"))
        );
    }
}
