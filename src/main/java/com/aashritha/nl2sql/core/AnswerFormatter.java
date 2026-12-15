package com.aashritha.nl2sql.core;

import org.springframework.stereotype.Component;

/**
 * Turns a result set into one short sentence. Deliberately simple and deterministic:
 * a single value becomes the answer, anything else becomes a row count.
 */
@Component
public class AnswerFormatter {

    public String format(QueryResult result) {
        if (result.rows().isEmpty()) {
            return "No rows matched.";
        }
        if (result.rows().size() == 1 && result.columns().size() == 1) {
            Object value = result.rows().get(0).get(0);
            return value == null ? "No value." : String.valueOf(value);
        }
        String rows = result.rowCount() + (result.rowCount() == 1 ? " row" : " rows");
        return result.truncated() ? rows + " (truncated)." : rows + ".";
    }
}
