package ru.itmo.cs2.exception;

import jakarta.persistence.PersistenceException;
import org.springframework.dao.DataAccessException;

import java.sql.SQLException;
import java.util.function.Supplier;


public final class DbErrors {

    private static final String SQLSTATE_UNIQUE_VIOLATION = "23505";
    private static final String SQLSTATE_FK_VIOLATION = "23503";
    private static final String SQLSTATE_CHECK_VIOLATION = "23514";

    private DbErrors() {
    }

    public static <T> T call(Supplier<T> action) {
        try {
            return action.get();
        } catch (DataAccessException | PersistenceException e) {
            throw translate(e);
        }
    }

    public static void run(Runnable action) {
        call(() -> {
            action.run();
            return null;
        });
    }


    static RuntimeException translate(RuntimeException original) {
        SQLException sql = findSqlException(original);
        if (sql == null) {
            return original;
        }
        String state = sql.getSQLState();
        String message = firstLine(sql.getMessage());
        if (SQLSTATE_UNIQUE_VIOLATION.equals(state)) {
            return new ConflictException("Такая запись уже существует: " + message);
        }
        if (SQLSTATE_FK_VIOLATION.equals(state) || SQLSTATE_CHECK_VIOLATION.equals(state)) {
            return new InvalidRequestException(message);
        }
        return new BusinessException(message);
    }

    private static SQLException findSqlException(Throwable e) {
        Throwable current = e;
        int depth = 0;
        while (current != null && depth++ < 20) {
            if (current instanceof SQLException sql) {
                return sql;
            }
            current = current.getCause();
        }
        return null;
    }


    static String firstLine(String message) {
        if (message == null) {
            return "Ошибка базы данных";
        }
        String line = message.strip();
        int nl = line.indexOf('\n');
        if (nl >= 0) {
            line = line.substring(0, nl).strip();
        }
        if (line.startsWith("ERROR:")) {
            line = line.substring("ERROR:".length()).strip();
        }
        return line;
    }
}
