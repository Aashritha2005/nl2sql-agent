package com.aashritha.nl2sql.core;

public record AskResult(
        String question,
        String sql,
        String answer,
        QueryResult result,
        long elapsedMs,
        String model) {
}
