package com.aashritha.nl2sql.core;

/** Thrown when the database refuses to run a query that passed the guard. */
public class SqlExecutionException extends RuntimeException {

    public SqlExecutionException(String message, Throwable cause) {
        super(message, cause);
    }

    public SqlExecutionException(String message) {
        super(message);
    }
}
