package com.aashritha.nl2sql.core;

/** Thrown when a statement is anything other than a single read-only SELECT. */
public class UnsafeSqlException extends RuntimeException {

    private final String rejectedSql;

    public UnsafeSqlException(String message) {
        this(message, null);
    }

    public UnsafeSqlException(String message, String rejectedSql) {
        super(message);
        this.rejectedSql = rejectedSql;
    }

    public String getRejectedSql() {
        return rejectedSql;
    }
}
