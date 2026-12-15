package com.aashritha.nl2sql.db;

import com.aashritha.nl2sql.core.SqlExecutionException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Reads the live schema (tables, columns, types, row counts) and renders it as text for the
 * model prompt. Nothing is hard-coded, so the prompt always matches the real database.
 */
@Component
public class SchemaProvider {

    private final ReadOnlyDatabase database;

    public SchemaProvider(ReadOnlyDatabase database) {
        this.database = database;
    }

    public String schema() {
        List<String> tables = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        try (Connection connection = database.open(); Statement statement = connection.createStatement()) {
            try (ResultSet rs = statement.executeQuery(
                    "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name")) {
                while (rs.next()) {
                    tables.add(rs.getString(1));
                }
            }
            for (String table : tables) {
                text.append("Table ").append(table).append(" (")
                        .append(count(connection, table)).append(" rows)\n");
                try (ResultSet columns = statement.executeQuery("PRAGMA table_info(\"" + table + "\")")) {
                    while (columns.next()) {
                        text.append("  ").append(columns.getString("name"))
                                .append(' ').append(columns.getString("type"))
                                .append(columns.getInt("pk") == 1 ? " PRIMARY KEY" : "")
                                .append('\n');
                    }
                }
            }
        } catch (SQLException e) {
            throw new SqlExecutionException("Could not read the database schema: " + e.getMessage(), e);
        }
        return text.toString().trim();
    }

    private int count(Connection connection, String table) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM \"" + table + "\"")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
