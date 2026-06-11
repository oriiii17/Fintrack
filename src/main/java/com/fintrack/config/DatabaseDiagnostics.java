package com.fintrack.config;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class DatabaseDiagnostics {
    private static final Logger LOG = Logger.getLogger(DatabaseDiagnostics.class.getName());

    private DatabaseDiagnostics() {
    }

    public static void logStartupInfo() {
        try (Connection connection = DatabaseConfig.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("""
                     SELECT DATABASE() AS db,
                            @@hostname AS host,
                            @@port AS port,
                            @@session.time_zone AS session_tz,
                            @@global.time_zone AS global_tz,
                            @@autocommit AS autocommit
                     """)) {
            if (rs.next()) {
                String db = rs.getString("db");
                String host = rs.getString("host");
                String port = rs.getString("port");
                String sessionTz = rs.getString("session_tz");
                String globalTz = rs.getString("global_tz");
                String autocommit = rs.getString("autocommit");
                LOG.info(() -> String.format(
                        "FINTRACK_DB_STARTUP | url=%s | db=%s | host=%s | port=%s | session_tz=%s | global_tz=%s | autocommit=%s | config=%s",
                        DatabaseConfig.url(),
                        db,
                        host,
                        port,
                        sessionTz,
                        globalTz,
                        autocommit,
                        DatabaseConfig.activeConfigSummary()
                ));
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Gagal membaca diagnostik database FinTrack.", e);
        }
    }
}
