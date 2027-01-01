package com.theragenx.minicase.cases.infrastructure;

import com.theragenx.minicase.cases.application.UnitOfWork;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

@Component
class SqliteUnitOfWork implements UnitOfWork {

    private final SqliteDatabase database;

    SqliteUnitOfWork(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public <T> T run(Supplier<T> work) {
        try (Connection conn = database.open()) {
            database.bind(conn);
            try {
                T result = work.get();
                if (!conn.getAutoCommit()) {
                    conn.commit();
                }
                return result;
            } catch (RuntimeException e) {
                if (!conn.getAutoCommit()) {
                    conn.rollback();
                }
                throw e;
            } finally {
                database.unbind();
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }
}
