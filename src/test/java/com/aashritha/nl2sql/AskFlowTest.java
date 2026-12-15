package com.aashritha.nl2sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** The whole path, with the deterministic stub standing in for the model. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "nl2sql.model=stub",
        "nl2sql.db.path=${java.io.tmpdir}/nl2sql-tests/ask-flow.db",
        "nl2sql.db.reset-on-start=true"
})
class AskFlowTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void answersAQuestionEndToEnd() throws Exception {
        mvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"How many students are there?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question").value("How many students are there?"))
                .andExpect(jsonPath("$.sql").value("SELECT COUNT(*) AS student_count FROM students"))
                .andExpect(jsonPath("$.answer").value("36"))
                .andExpect(jsonPath("$.columns[0]").value("student_count"))
                .andExpect(jsonPath("$.rows[0][0]").value(36))
                .andExpect(jsonPath("$.rowCount").value(1))
                .andExpect(jsonPath("$.model").value("stub"));
    }

    @Test
    void answersAJoinQuestion() throws Exception {
        mvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"How many students are enrolled in each course?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sql").value(org.hamcrest.Matchers.containsString("GROUP BY")))
                .andExpect(jsonPath("$.columns[0]").value("code"))
                .andExpect(jsonPath("$.rows.length()").value(14));
    }

    @Test
    void unknownQuestionIsReportedAsAModelProblem() throws Exception {
        mvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"What is the weather in Hyderabad?\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("model_unavailable"));
    }

    @Test
    void blankQuestionIsRejected() throws Exception {
        mvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad_request"));
    }

    @Test
    void schemaEndpointDescribesTheSeededDatabase() throws Exception {
        String body = mvc.perform(get("/api/schema"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body).contains("Table students (36 rows)");
        assertThat(body).contains("roll_no");
        assertThat(body).contains("Table enrollments (137 rows)");
    }

    @Test
    void homePageIsServed() throws Exception {
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk());
    }
}
