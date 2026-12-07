package com.apexinsight.data;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class SchemaMigrationRunner {
    private SchemaMigrationRunner() {
    }

    public static void apply(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS schema_migrations (
                        version INTEGER PRIMARY KEY,
                        applied_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
        }
        apply(connection, 1, """
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT NOT NULL UNIQUE,
                    full_name TEXT NOT NULL,
                    role TEXT NOT NULL CHECK (role IN ('MANAGER', 'EMPLOYEE')),
                    department TEXT NOT NULL DEFAULT '',
                    password_salt TEXT NOT NULL,
                    password_hash TEXT NOT NULL
                );
                CREATE TABLE IF NOT EXISTS evaluations (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                    manager_id INTEGER NOT NULL REFERENCES users(id),
                    rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
                    feedback TEXT NOT NULL,
                    created_at TEXT NOT NULL
                );
                CREATE TABLE IF NOT EXISTS goals (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    due_date TEXT NOT NULL,
                    status TEXT NOT NULL,
                    progress INTEGER NOT NULL CHECK (progress BETWEEN 0 AND 100)
                );
                CREATE INDEX IF NOT EXISTS idx_evaluations_employee ON evaluations(employee_id, created_at DESC);
                CREATE INDEX IF NOT EXISTS idx_goals_employee ON goals(employee_id, due_date);
                """);
        apply(connection, 2, """
                ALTER TABLE users ADD COLUMN job_title TEXT NOT NULL DEFAULT '';
                """);
    }

    private static void apply(Connection connection, int version, String sql) throws SQLException {
        try (var check = connection.prepareStatement("SELECT 1 FROM schema_migrations WHERE version = ?")) {
            check.setInt(1, version);
            if (check.executeQuery().next()) return;
        }
        connection.setAutoCommit(false);
        try (Statement statement = connection.createStatement()) {
            for (String command : sql.split(";")) {
                String trimmed = command.strip();
                if (trimmed.isEmpty()) continue;
                try {
                    statement.execute(trimmed);
                } catch (SQLException exception) {
                    if (version != 2 || !trimmed.toUpperCase().contains("ADD COLUMN JOB_TITLE")) {
                        throw exception;
                    }
                }
            }
            try (var record = connection.prepareStatement(
                    "INSERT OR IGNORE INTO schema_migrations(version) VALUES (?)")) {
                record.setInt(1, version);
                record.executeUpdate();
            }
            connection.commit();
        } catch (SQLException | RuntimeException exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(true);
        }
    }
}
