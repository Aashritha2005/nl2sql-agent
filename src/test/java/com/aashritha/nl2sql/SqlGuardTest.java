package com.aashritha.nl2sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.aashritha.nl2sql.core.SqlGuard;
import com.aashritha.nl2sql.core.UnsafeSqlException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SqlGuardTest {

    private final SqlGuard guard = new SqlGuard();

    @Test
    void acceptsAPlainSelect() {
        String sql = "SELECT COUNT(*) FROM students";
        assertThat(guard.validate(sql)).isEqualTo(sql);
    }

    @Test
    void acceptsJoinsAggregatesAndSubqueries() {
        guard.validate("SELECT d.name, COUNT(s.id) FROM departments d JOIN students s ON s.department_id = d.id "
                + "WHERE s.cgpa > (SELECT AVG(cgpa) FROM students) GROUP BY d.name");
    }

    @Test
    void acceptsACommonTableExpression() {
        guard.validate("WITH top AS (SELECT * FROM students ORDER BY cgpa DESC LIMIT 5) "
                + "SELECT roll_no, cgpa FROM top");
    }

    @ParameterizedTest(name = "rejects {0}")
    @ValueSource(strings = {
            "INSERT INTO students (name) VALUES ('x')",
            "UPDATE students SET cgpa = 10",
            "DELETE FROM students",
            "DROP TABLE students",
            "ALTER TABLE students ADD COLUMN nickname TEXT",
            "CREATE TABLE evil (id INTEGER)",
            "TRUNCATE TABLE students",
            "REPLACE INTO students (id, roll_no, name, batch, cgpa, department_id, city) "
                    + "VALUES (1, 'x', 'x', 2023, 9, 1, 'x')"
    })
    void rejectsAnythingThatIsNotASelect(String sql) {
        assertThatThrownBy(() -> guard.validate(sql))
                .isInstanceOf(UnsafeSqlException.class)
                .hasMessageContaining("Only read-only SELECT statements are allowed");
    }

    @Test
    @DisplayName("a SELECT followed by a destructive statement is rejected, not silently truncated")
    void rejectsStackedStatements() {
        assertThatThrownBy(() -> guard.validate("SELECT 1; DROP TABLE students"))
                .isInstanceOf(UnsafeSqlException.class)
                .hasMessageContaining("Only one statement may run");
    }

    @Test
    void rejectsAttach() {
        assertThatThrownBy(() -> guard.validate("ATTACH DATABASE '/tmp/other.db' AS other"))
                .isInstanceOf(UnsafeSqlException.class);
    }

    @Test
    void rejectsPragmas() {
        assertThatThrownBy(() -> guard.validate("PRAGMA writable_schema = ON"))
                .isInstanceOf(UnsafeSqlException.class);
    }

    @Test
    void rejectsEmptyInput() {
        assertThatThrownBy(() -> guard.validate("   "))
                .isInstanceOf(UnsafeSqlException.class)
                .hasMessageContaining("No SQL was produced");
        assertThatThrownBy(() -> guard.validate(null))
                .isInstanceOf(UnsafeSqlException.class);
    }

    @Test
    void keepsTheRejectedSqlForTheApiResponse() {
        try {
            guard.validate("DROP TABLE students");
        } catch (UnsafeSqlException e) {
            assertThat(e.getRejectedSql()).isEqualTo("DROP TABLE students");
            assertThat(e.getMessage()).contains("DROP");
            return;
        }
        throw new AssertionError("expected a rejection");
    }
}
