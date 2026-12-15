package com.aashritha.nl2sql.core;

import com.aashritha.nl2sql.Nl2SqlProperties;
import com.aashritha.nl2sql.db.SchemaProvider;
import com.aashritha.nl2sql.model.SqlModelClient;
import org.springframework.stereotype.Service;

/**
 * question -> prompt -> model -> cleaned SQL -> guard -> read-only execution -> answer.
 * Nothing here trusts the model: the SQL is checked before it is run.
 */
@Service
public class QuestionToSqlService {

    private final SqlModelClient model;
    private final SqlGuard guard;
    private final QueryExecutor executor;
    private final SchemaProvider schemaProvider;
    private final AnswerFormatter formatter;
    private final Nl2SqlProperties properties;

    public QuestionToSqlService(SqlModelClient model,
                                SqlGuard guard,
                                QueryExecutor executor,
                                SchemaProvider schemaProvider,
                                AnswerFormatter formatter,
                                Nl2SqlProperties properties) {
        this.model = model;
        this.guard = guard;
        this.executor = executor;
        this.schemaProvider = schemaProvider;
        this.formatter = formatter;
        this.properties = properties;
    }

    public AskResult ask(String question) {
        String trimmed = question == null ? "" : question.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Ask a question first.");
        }

        String schema = schemaProvider.schema();
        String rawSql = model.generateSql(trimmed, schema);
        String sql = guard.validate(SqlTextCleaner.clean(rawSql));

        long started = System.nanoTime();
        QueryResult result = executor.run(sql);
        long elapsedMs = (System.nanoTime() - started) / 1_000_000L;

        return new AskResult(trimmed, sql, formatter.format(result), result, elapsedMs, properties.getModel());
    }
}
