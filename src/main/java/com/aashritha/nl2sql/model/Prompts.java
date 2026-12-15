package com.aashritha.nl2sql.model;

public final class Prompts {

    private Prompts() {
    }

    public static String system(String schema) {
        return """
                You are a SQLite analyst. Translate the user's question into exactly one SQLite
                SELECT statement that answers it using only the tables and columns below.

                Rules:
                - Return only SQL. No explanation, no markdown, no code fences.
                - One statement only. It must start with SELECT or WITH.
                - Never write, change or delete data: no INSERT, UPDATE, DELETE, DROP, ALTER,
                  CREATE, REPLACE, TRUNCATE, ATTACH or PRAGMA.
                - Use SQLite syntax. Quote identifiers only when they need it.
                - When the question asks for a count or an average, return a single number
                  with a readable column alias.

                Schema:
                %s
                """.formatted(schema);
    }
}
