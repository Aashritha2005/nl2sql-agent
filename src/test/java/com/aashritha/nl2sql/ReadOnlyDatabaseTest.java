package com.aashritha.nl2sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.aashritha.nl2sql.db.ReadOnlyDatabase;
import com.aashritha.nl2sql.db.SqlScriptRunner;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The second line of defence, tested on its own: even with the guard switched off, the
 * connection refuses to change data.
 */
class ReadOnlyDatabaseTest {

    @TempDir
    Path tempDir;

    private ReadOnlyDatabase database;

    @BeforeEach
    void seed() throws Exception {
        Path file = tempDir.resolve("college.db");
        Nl2SqlProperties properties = new Nl2SqlProperties();
        properties.getDb().setPath(file.toString());
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file)) {
            SqlScriptRunner.run(connection, "/db/schema.sql");
            SqlScriptRunner.run(connection, "/db/seed.sql");
        }
        database = new ReadOnlyDatabase(properties);
    }

    @Test
    void insertIsRejectedBySqliteItself() throws Exception {
        try (Connection connection = database.open(); Statement statement = connection.createStatement()) {
            assertThatThrownBy(() -> statement.execute(
                    "INSERT INTO departments (id, name, building) VALUES (99, 'Injected', 'Block Z')"))
                    .isInstanceOf(SQLException.class);
        }
        assertThat(countDepartments()).isEqualTo(6);
    }

    @Test
    void deleteAndDropAreRejectedToo() throws Exception {
        try (Connection connection = database.open(); Statement statement = connection.createStatement()) {
            assertThatThrownBy(() -> statement.execute("DELETE FROM enrollments")).isInstanceOf(SQLException.class);
            assertThatThrownBy(() -> statement.execute("DROP TABLE students")).isInstanceOf(SQLException.class);
        }
        assertThat(countRows("enrollments")).isEqualTo(137);
        assertThat(countRows("students")).isEqualTo(36);
    }

    @Test
    void selectsStillWork() throws Exception {
        try (Connection connection = database.open();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM students")) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getInt(1)).isEqualTo(36);
        }
    }

    private int countDepartments() throws SQLException {
        return countRows("departments");
    }

    private int countRows(String table) throws SQLException {
        try (Connection connection = database.open();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getInt(1) : -1;
        }
    }
}
