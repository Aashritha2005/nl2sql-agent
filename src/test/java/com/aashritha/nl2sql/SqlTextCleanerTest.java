package com.aashritha.nl2sql;

import static org.assertj.core.api.Assertions.assertThat;

import com.aashritha.nl2sql.core.SqlTextCleaner;
import org.junit.jupiter.api.Test;

class SqlTextCleanerTest {

    @Test
    void stripsCodeFences() {
        assertThat(SqlTextCleaner.clean("```sql\nSELECT 1 FROM students;\n```"))
                .isEqualTo("SELECT 1 FROM students");
    }

    @Test
    void dropsProseBeforeTheStatement() {
        assertThat(SqlTextCleaner.clean("Here is the query:\nSELECT COUNT(*) FROM students"))
                .isEqualTo("SELECT COUNT(*) FROM students");
    }

    @Test
    void dropsTrailingSemicolonAndFence() {
        assertThat(SqlTextCleaner.clean("SELECT 1;\n```"))
                .isEqualTo("SELECT 1");
    }

    @Test
    void keepsCommonTableExpressions() {
        assertThat(SqlTextCleaner.clean("Sure!\n```sql\nWITH x AS (SELECT 1 AS n) SELECT n FROM x\n```"))
                .isEqualTo("WITH x AS (SELECT 1 AS n) SELECT n FROM x");
    }

    @Test
    void handlesNull() {
        assertThat(SqlTextCleaner.clean(null)).isEmpty();
    }
}
