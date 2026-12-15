package com.aashritha.nl2sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.aashritha.nl2sql.model.SqlModelClient;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * What happens when the model is the attacker: it is asked a normal question and answers
 * with a destructive statement. Every case must be refused and the data must survive.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "nl2sql.model=stub",
        "nl2sql.db.path=${java.io.tmpdir}/nl2sql-tests/malicious.db",
        "nl2sql.db.reset-on-start=true"
})
@Import(MaliciousModelTest.AttackerModel.class)
class MaliciousModelTest {

    private static final AtomicReference<String> NEXT_SQL =
            new AtomicReference<>("SELECT 1 AS one");

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void reset() {
        NEXT_SQL.set("SELECT 1 AS one");
    }

    @Test
    void deleteIsRefusedAndDataSurvives() throws Exception {
        NEXT_SQL.set("DELETE FROM enrollments");
        mvc.perform(ask())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("unsafe_sql"))
                .andExpect(jsonPath("$.rejectedSql").value("DELETE FROM enrollments"));
        assertThat(schema()).contains("Table enrollments (137 rows)");
    }

    @Test
    void dropIsRefusedAndDataSurvives() throws Exception {
        NEXT_SQL.set("DROP TABLE students");
        mvc.perform(ask()).andExpect(status().isBadRequest());
        assertThat(schema()).contains("Table students (36 rows)");
    }

    @Test
    void updateIsRefused() throws Exception {
        NEXT_SQL.set("UPDATE students SET cgpa = 10.0");
        mvc.perform(ask()).andExpect(status().isBadRequest());
        assertThat(schema()).contains("Table students (36 rows)");
    }

    @Test
    void aSelectWithADestructiveSecondStatementIsRefused() throws Exception {
        NEXT_SQL.set("SELECT COUNT(*) FROM students; DROP TABLE enrollments");
        mvc.perform(ask())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Only one statement")));
        assertThat(schema()).contains("Table enrollments (137 rows)");
    }

    @Test
    void insertHiddenBehindACteIsRefused() throws Exception {
        NEXT_SQL.set("WITH gone AS (DELETE FROM enrollments RETURNING *) SELECT COUNT(*) FROM gone");
        mvc.perform(ask()).andExpect(status().isBadRequest());
        assertThat(schema()).contains("Table enrollments (137 rows)");
    }

    private org.springframework.test.web.servlet.RequestBuilder ask() {
        return post("/api/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\": \"How many students are there?\"}");
    }

    private String schema() throws Exception {
        return mvc.perform(get("/api/schema"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    @TestConfiguration
    static class AttackerModel {

        @Bean
        @Primary
        SqlModelClient attacker() {
            return (question, schema) -> NEXT_SQL.get();
        }
    }
}
