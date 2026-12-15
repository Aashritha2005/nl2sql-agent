package com.aashritha.nl2sql;

import static org.assertj.core.api.Assertions.assertThat;

import com.aashritha.nl2sql.core.QueryExecutor;
import com.aashritha.nl2sql.core.QueryResult;
import com.aashritha.nl2sql.db.ReadOnlyDatabase;
import com.aashritha.nl2sql.db.SqlScriptRunner;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class QueryExecutorTest {

    @TempDir
    Path tempDir;

    private QueryExecutor executor;

    @BeforeEach
    void setUp() throws Exception {
        Path file = tempDir.resolve("college.db");
        Nl2SqlProperties properties = new Nl2SqlProperties();
        properties.getDb().setPath(file.toString());
        properties.getQuery().setMaxRows(3);
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file)) {
            SqlScriptRunner.run(connection, "/db/schema.sql");
            SqlScriptRunner.run(connection, "/db/seed.sql");
        }
        executor = new QueryExecutor(new ReadOnlyDatabase(properties), properties);
    }

    @Test
    void returnsColumnsAndRows() {
        QueryResult result = executor.run("SELECT roll_no, cgpa FROM students ORDER BY roll_no LIMIT 2");
        assertThat(result.columns()).containsExactly("roll_no", "cgpa");
        assertThat(result.rowCount()).isEqualTo(2);
        assertThat(result.truncated()).isFalse();
    }

    @Test
    void capsRowsAndFlagsTruncation() {
        QueryResult result = executor.run("SELECT * FROM students ORDER BY id");
        assertThat(result.rowCount()).isEqualTo(3);
        assertThat(result.truncated()).isTrue();
    }

    @Test
    void runsAggregates() {
        QueryResult result = executor.run("SELECT COUNT(*) AS students FROM students");
        assertThat(result.rows()).hasSize(1);
        assertThat(((Number) result.rows().get(0).get(0)).intValue()).isEqualTo(36);
    }
}
