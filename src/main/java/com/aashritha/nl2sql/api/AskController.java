package com.aashritha.nl2sql.api;

import com.aashritha.nl2sql.core.QuestionToSqlService;
import com.aashritha.nl2sql.db.SchemaProvider;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AskController {

    private final QuestionToSqlService service;
    private final SchemaProvider schemaProvider;

    public AskController(QuestionToSqlService service, SchemaProvider schemaProvider) {
        this.service = service;
        this.schemaProvider = schemaProvider;
    }

    @PostMapping("/ask")
    public AskResponse ask(@RequestBody(required = false) AskRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Send a JSON body like {\"question\": \"...\"}.");
        }
        return AskResponse.from(service.ask(request.question()));
    }

    @GetMapping("/schema")
    public Map<String, String> schema() {
        return Map.of("schema", schemaProvider.schema());
    }
}
