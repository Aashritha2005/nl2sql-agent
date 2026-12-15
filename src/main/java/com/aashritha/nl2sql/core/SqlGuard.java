package com.aashritha.nl2sql.core;

import java.util.List;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.Statements;
import net.sf.jsqlparser.statement.select.Select;
import org.springframework.stereotype.Component;

/**
 * First line of defence: the statement is parsed and must be exactly one SELECT.
 * A regex is not enough ("SELECT 1; DROP TABLE students" is a SELECT too), so this uses a
 * real SQL parser and counts statements.
 *
 * The second line of defence lives in {@link com.aashritha.nl2sql.db.ReadOnlyDatabase}:
 * queries run on a SQLite connection opened read-only, so even a statement this guard
 * misses cannot change data.
 */
@Component
public class SqlGuard {

    public String validate(String sql) {
        if (sql == null || sql.isBlank()) {
            throw new UnsafeSqlException("No SQL was produced for this question.");
        }
        String candidate = sql.trim();

        Statements statements;
        try {
            statements = CCJSqlParserUtil.parseStatements(candidate);
        } catch (Exception e) {
            throw new UnsafeSqlException(
                    "The SQL could not be parsed, so it was not run (" + e.getMessage() + ").", candidate);
        }

        List<Statement> parsed = statements.getStatements();
        if (parsed == null || parsed.isEmpty()) {
            throw new UnsafeSqlException("No SQL statement found in the model output.", candidate);
        }
        if (parsed.size() > 1) {
            throw new UnsafeSqlException(
                    "Only one statement may run; the model produced " + parsed.size() + ".", candidate);
        }

        Statement only = parsed.get(0);
        if (!(only instanceof Select)) {
            throw new UnsafeSqlException(
                    "Only read-only SELECT statements are allowed. Rejected a "
                            + only.getClass().getSimpleName().toUpperCase() + " statement.", candidate);
        }
        return candidate;
    }
}
