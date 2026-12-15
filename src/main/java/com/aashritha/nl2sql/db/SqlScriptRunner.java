package com.aashritha.nl2sql.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Runs a plain .sql script (no comments with semicolons inside, one statement per ';'). */
public final class SqlScriptRunner {

    private SqlScriptRunner() {
    }

    public static void run(Connection connection, String classpathResource) throws SQLException, IOException {
        String script = read(classpathResource);
        try (Statement statement = connection.createStatement()) {
            for (String part : script.split(";")) {
                String sql = stripCommentLines(part).trim();
                if (!sql.isEmpty()) {
                    statement.execute(sql);
                }
            }
        }
    }

    static String read(String classpathResource) throws IOException {
        try (InputStream in = SqlScriptRunner.class.getResourceAsStream(classpathResource)) {
            if (in == null) {
                throw new IOException("Missing classpath resource: " + classpathResource);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String stripCommentLines(String sql) {
        StringBuilder kept = new StringBuilder();
        for (String line : sql.split("\n")) {
            if (!line.trim().startsWith("--")) {
                kept.append(line).append('\n');
            }
        }
        return kept.toString();
    }
}
