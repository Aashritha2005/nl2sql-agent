package com.aashritha.nl2sql.core;

import com.aashritha.nl2sql.Nl2SqlProperties;
import com.aashritha.nl2sql.db.ReadOnlyDatabase;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Runs one validated SELECT on the read-only connection and collects the rows. */
@Component
public class QueryExecutor {

    private static final Logger log = LoggerFactory.getLogger(QueryExecutor.class);

    private final ReadOnlyDatabase database;
    private final Nl2SqlProperties properties;

    public QueryExecutor(ReadOnlyDatabase database, Nl2SqlProperties properties) {
        this.database = database;
        this.properties = properties;
    }

    public QueryResult run(String sql) {
        int maxRows = Math.max(1, properties.getQuery().getMaxRows());
        try (Connection connection = database.open();
             Statement statement = connection.createStatement()) {
            applyTimeout(statement);
            try (ResultSet rs = statement.executeQuery(sql)) {
                ResultSetMetaData meta = rs.getMetaData();
                int columnCount = meta.getColumnCount();
                List<String> columns = new ArrayList<>(columnCount);
                for (int i = 1; i <= columnCount; i++) {
                    columns.add(meta.getColumnLabel(i));
                }
                List<List<Object>> rows = new ArrayList<>();
                boolean truncated = false;
                while (rs.next()) {
                    if (rows.size() >= maxRows) {
                        truncated = true;
                        break;
                    }
                    List<Object> row = new ArrayList<>(columnCount);
                    for (int i = 1; i <= columnCount; i++) {
                        row.add(normalise(rs.getObject(i)));
                    }
                    rows.add(row);
                }
                return new QueryResult(List.copyOf(columns), List.copyOf(rows), truncated);
            }
        } catch (SQLException e) {
            throw new SqlExecutionException("The database rejected the query: " + e.getMessage(), e);
        }
    }

    private void applyTimeout(Statement statement) {
        try {
            statement.setQueryTimeout(Math.max(1, properties.getQuery().getTimeoutSeconds()));
        } catch (SQLException | UnsupportedOperationException e) {
            log.debug("Driver does not support query timeouts: {}", e.getMessage());
        }
    }

    private Object normalise(Object value) {
        if (value == null || value instanceof Number || value instanceof String || value instanceof Boolean) {
            return value;
        }
        if (value instanceof byte[] bytes) {
            return "<" + bytes.length + " bytes>";
        }
        return value.toString();
    }
}
