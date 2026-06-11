package com.fintrack.config;

import com.fintrack.model.dao.DataAccessException;

import java.sql.Connection;
import java.sql.SQLException;

public final class JdbcTx {
    private JdbcTx() {
    }

    public static <T> T inTransaction(SqlFunction<Connection, T> work) {
        try (Connection connection = DatabaseConfig.getConnection()) {
            boolean oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T result = work.apply(connection);
                connection.commit();
                return result;
            } catch (Exception e) {
                connection.rollback();
                if (e instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new DataAccessException("Transaksi database gagal.", e);
            } finally {
                connection.setAutoCommit(oldAutoCommit);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Gagal membuka transaksi database.", e);
        }
    }

    @FunctionalInterface
    public interface SqlFunction<C, R> {
        R apply(C connection) throws Exception;
    }
}
