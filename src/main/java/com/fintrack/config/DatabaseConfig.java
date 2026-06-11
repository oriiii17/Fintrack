package com.fintrack.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConfig {
    private static final Properties PROPS = new Properties();

    static {
        try (InputStream input = DatabaseConfig.class.getResourceAsStream("/fintrack-db.properties")) {
            if (input != null) {
                PROPS.load(input);
            }
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Gagal membaca konfigurasi database: " + e.getMessage());
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("MySQL Connector/J tidak ditemukan. Pastikan dependency mysql-connector-j aktif di pom.xml.");
        }
    }

    private DatabaseConfig() {
    }

    public static String dbName() {
        return value("FINTRACK_DB_NAME", "db.name", "fintrack");
    }

    public static String serverUrl() {
        return value("FINTRACK_DB_SERVER_URL", "db.serverUrl", "jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true&connectionTimeZone=Asia/Jakarta");
    }

    public static String url() {
        return value("FINTRACK_DB_URL", "db.url", "jdbc:mysql://localhost:3306/fintrack?useSSL=false&allowPublicKeyRetrieval=true&connectionTimeZone=Asia/Jakarta");
    }

    public static String user() {
        return value("FINTRACK_DB_USER", "db.user", "root");
    }

    public static String password() {
        return value("FINTRACK_DB_PASSWORD", "db.password", "");
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url(), user(), password());
    }

    public static Connection getServerConnection() throws SQLException {
        return DriverManager.getConnection(serverUrl(), user(), password());
    }

    public static String activeConfigSummary() {
        return "dbName=" + dbName()
                + ", serverUrlSource=" + source("FINTRACK_DB_SERVER_URL", "db.serverUrl")
                + ", urlSource=" + source("FINTRACK_DB_URL", "db.url")
                + ", userSource=" + source("FINTRACK_DB_USER", "db.user")
                + ", passwordSource=" + source("FINTRACK_DB_PASSWORD", "db.password");
    }

    private static String value(String envKey, String propKey, String defaultValue) {
        String env = System.getenv(envKey);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        return PROPS.getProperty(propKey, defaultValue).trim();
    }

    private static String source(String envKey, String propKey) {
        String env = System.getenv(envKey);
        if (env != null && !env.isBlank()) {
            return envKey;
        }
        if (PROPS.containsKey(propKey)) {
            return "fintrack-db.properties:" + propKey;
        }
        return "default";
    }
}
