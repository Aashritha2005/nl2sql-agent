package com.aashritha.nl2sql.api;

import com.aashritha.nl2sql.core.AskResult;
import java.util.List;

public record AskResponse(
        String question,
        String sql,
        String answer,
        List<String> columns,
        List<List<Object>> rows,
        int rowCount,
        boolean truncated,
        long elapsedMs,
        String model) {

    public static AskResponse from(AskResult result) {
        return new AskResponse(
                result.question(),
                result.sql(),
                result.answer(),
                result.result().columns(),
                result.result().rows(),
                result.result().rowCount(),
                result.result().truncated(),
                result.elapsedMs(),
                result.model());
    }
}
