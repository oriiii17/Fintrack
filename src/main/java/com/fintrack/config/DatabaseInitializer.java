package com.fintrack.config;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public final class DatabaseInitializer {
    private DatabaseInitializer() {
    }

    public static void initialize() {
        try (Connection serverConnection = DatabaseConfig.getServerConnection();
             Statement statement = serverConnection.createStatement()) {
            statement.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + DatabaseConfig.dbName() + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membuat database FinTrack: " + e.getMessage(), e);
        }

        try (Connection connection = DatabaseConfig.getConnection();
             Statement statement = connection.createStatement()) {
            for (String sql : schemaStatements()) {
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
            migrateExistingSchema(connection);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menginisialisasi/migrasi skema database FinTrack: " + e.getMessage(), e);
        }
    }

    private static void migrateExistingSchema(Connection connection) throws SQLException {
        ensureColumn(connection, "users", "email", "ALTER TABLE users ADD COLUMN email VARCHAR(100) NULL");
        ensureColumn(connection, "users", "initials", "ALTER TABLE users ADD COLUMN initials VARCHAR(8) NULL");
        ensureColumn(connection, "users", "foto_profil", "ALTER TABLE users ADD COLUMN foto_profil VARCHAR(255) NULL");
        ensureColumn(connection, "users", "tema", "ALTER TABLE users ADD COLUMN tema VARCHAR(30) NOT NULL DEFAULT 'light'");
        ensureColumn(connection, "users", "tour_seen", "ALTER TABLE users ADD COLUMN tour_seen BOOLEAN NOT NULL DEFAULT FALSE");
        ensureColumn(connection, "goals", "id_kategori", "ALTER TABLE goals ADD COLUMN id_kategori INT NULL AFTER id_user");
        ensureColumn(connection, "goals", "nominal_saat_ini", "ALTER TABLE goals ADD COLUMN nominal_saat_ini DECIMAL(15,2) NOT NULL DEFAULT 0");
        ensureColumn(connection, "goals", "tanggal_target", "ALTER TABLE goals ADD COLUMN tanggal_target DATE NULL");
        ensureColumn(connection, "insight", "prioritas", "ALTER TABLE insight ADD COLUMN prioritas VARCHAR(20) NOT NULL DEFAULT 'RENDAH'");
        ensureIndex(connection, "transaksi", "idx_transaksi_user_tanggal", "CREATE INDEX idx_transaksi_user_tanggal ON transaksi(id_user, tanggal)");
        ensureIndex(connection, "transaksi", "idx_transaksi_user_jenis", "CREATE INDEX idx_transaksi_user_jenis ON transaksi(id_user, jenis)");
        ensureIndex(connection, "insight", "idx_insight_user_prioritas", "CREATE INDEX idx_insight_user_prioritas ON insight(id_user, prioritas)");
    }

    private static void ensureColumn(Connection connection, String table, String column, String alterSql) throws SQLException {
        if (!columnExists(connection, table, column)) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(alterSql);
            }
        }
    }

    private static boolean columnExists(Connection connection, String table, String column) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = DATABASE()
                  AND table_name = ?
                  AND column_name = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static void ensureIndex(Connection connection, String table, String index, String createSql) throws SQLException {
        if (!indexExists(connection, table, index)) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(createSql);
            }
        }
    }

    private static boolean indexExists(Connection connection, String table, String index) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM information_schema.statistics
                WHERE table_schema = DATABASE()
                  AND table_name = ?
                  AND index_name = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, index);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static List<String> schemaStatements() {
        InputStream input = DatabaseInitializer.class.getResourceAsStream("/sql/schema.sql");
        if (input == null) {
            throw new IllegalStateException("Resource /sql/schema.sql tidak ditemukan.");
        }
        String content = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))
                .lines()
                .collect(Collectors.joining("\n"));
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : content.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("--") || trimmed.startsWith("#")) {
                continue;
            }
            current.append(line).append('\n');
            if (trimmed.endsWith(";")) {
                statements.add(current.toString().replaceFirst(";\\s*$", ""));
                current.setLength(0);
            }
        }
        if (!current.toString().isBlank()) {
            statements.add(current.toString());
        }
        return statements;
    }
}
