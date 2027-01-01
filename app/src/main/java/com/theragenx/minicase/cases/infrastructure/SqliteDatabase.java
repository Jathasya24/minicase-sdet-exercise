package com.theragenx.minicase.cases.infrastructure;

import com.theragenx.minicase.shared.config.ExerciseFiles;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.sqlite.SQLiteConfig;
import org.springframework.stereotype.Component;

/**
 * The SQLite file. Each unit of work gets its own connection. Reads run on their own; the first
 * write of a unit of work opens its transaction.
 */
@Component
class SqliteDatabase {

    private static final List<String> SCHEMA = List.of(
            """
            CREATE TABLE IF NOT EXISTS cases (
                case_id       TEXT PRIMARY KEY,
                receipt_date  TEXT,
                reporter_type TEXT,
                patient_age   INTEGER,
                confidence    TEXT NOT NULL DEFAULT '{}',
                created_at    TEXT NOT NULL,
                updated_at    TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS events (
                record_id  INTEGER PRIMARY KEY AUTOINCREMENT,
                case_id    TEXT NOT NULL REFERENCES cases(case_id) ON DELETE CASCADE,
                term       TEXT,
                serious    INTEGER,
                onset_date TEXT,
                confidence TEXT NOT NULL DEFAULT '{}'
            )""");

    private final ThreadLocal<Connection> current = new ThreadLocal<>();

    @PostConstruct
    void createTables() {
        try (Connection conn = open(); Statement statement = conn.createStatement()) {
            for (String sql : SCHEMA) {
                statement.execute(sql);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot create the tables", e);
        }
    }

    Connection open() throws SQLException {
        Path path = ExerciseFiles.databaseFile();
        try {
            Files.createDirectories(path.toAbsolutePath().getParent());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create the database folder", e);
        }
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        config.setBusyTimeout(5000);
        return config.createConnection("jdbc:sqlite:" + path);
    }

    void bind(Connection conn) {
        current.set(conn);
    }

    void unbind() {
        current.remove();
    }

    private Connection connection() {
        Connection conn = current.get();
        if (conn == null) {
            throw new IllegalStateException("No unit of work is running");
        }
        return conn;
    }

    void write(String sql, Object... params) {
        Connection conn = connection();
        try {
            if (conn.getAutoCommit()) {
                conn.setAutoCommit(false);
            }
            try (PreparedStatement statement = conn.prepareStatement(sql)) {
                bind(statement, params);
                statement.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    List<Map<String, Object>> query(String sql, Object... params) {
        try (PreparedStatement statement = connection().prepareStatement(sql)) {
            bind(statement, params);
            try (ResultSet rows = statement.executeQuery()) {
                ResultSetMetaData meta = rows.getMetaData();
                List<Map<String, Object>> result = new ArrayList<>();
                while (rows.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        row.put(meta.getColumnLabel(i), rows.getObject(i));
                    }
                    result.add(row);
                }
                return result;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private static void bind(PreparedStatement statement, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            statement.setObject(i + 1, params[i]);
        }
    }
}
