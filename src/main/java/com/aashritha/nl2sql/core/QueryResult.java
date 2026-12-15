package com.aashritha.nl2sql.core;

import java.util.List;

public record QueryResult(List<String> columns, List<List<Object>> rows, boolean truncated) {

    public int rowCount() {
        return rows.size();
    }
}
