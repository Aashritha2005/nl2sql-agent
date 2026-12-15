# nl2sql-agent

Ask a database questions in plain English. A local language model writes the SQL, the app
runs it read-only, and you see the answer next to the SQL it used.

Java 17, Spring Boot 3.5, Spring AI, SQLite.

## What it does

The app ships with a small college database: departments, instructors, courses, students and
enrollments (36 students, 14 courses, 137 enrollments, seeded on first start). You send a
question to `POST /api/ask`. The question and the live schema go to a model, the model returns
a SQL statement, the statement is checked, run on a read-only connection, and the response
carries the answer, the rows and the exact SQL.

```
question -> prompt (schema included) -> model -> SQL
         -> guard: exactly one statement, must be a SELECT
         -> read-only SQLite connection
         -> {answer, sql, columns, rows}
```

## Safety: two independent layers

**1. The guard (`core/SqlGuard`).** The model output is parsed with JSqlParser (not a regex,
because `SELECT 1; DROP TABLE students` is also a SELECT). It must parse as exactly one
statement and that statement must be a `Select`. Anything else is refused before the database
is touched, and the API answers `400` with the rejected SQL.

**2. The connection (`db/ReadOnlyDatabase`).** Every query runs on a connection opened with
SQLite `mode=ro` plus `PRAGMA query_only = ON`. Even if a write slipped past the guard, SQLite
itself refuses it. `ReadOnlyDatabaseTest` proves this by trying `INSERT`, `DELETE` and `DROP`
directly on that connection.

`MaliciousModelTest` plays the attacker: a fake model that answers normal questions with
`DELETE FROM enrollments`, `DROP TABLE students`, `UPDATE students SET cgpa = 10`,
`SELECT COUNT(*) FROM students; DROP TABLE enrollments`, and a `WITH ... DELETE ... RETURNING`
statement. Every one is refused and the row counts are unchanged afterwards.

## Run it

You need JDK 17+ and Maven.

Offline, no model, no API key (this is how the example session below was produced):

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--nl2sql.model=stub
```

The stub (`model/RuleBasedSqlModelClient`) is a keyword lookup, not AI: it answers about a dozen
demo questions and returns a clear error for anything else. It exists so the app and the test
suite run end to end with no model installed and no cost.

With a real local model:

```bash
mvn spring-boot:run
```

Then open http://localhost:8080 for the small web page, or use the API.

## Ollama setup

1. Install Ollama: https://ollama.com/download (macOS, Linux, Windows).
2. Pull a model that is good at SQL, for example:

   ```bash
   ollama pull qwen2.5-coder:7b
   ```

   A smaller option is `qwen2.5-coder:1.5b` if your machine has little RAM.
3. Make sure Ollama is running (`ollama serve`, or the desktop app).
4. Start the app normally. It reads `spring.ai.ollama.base-url` (default
   `http://localhost:11434`) and `spring.ai.ollama.chat.options.model` from
   `src/main/resources/application.yml`.

To use a different model, change that property, or pass it on the command line:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--spring.ai.ollama.chat.options.model=llama3.2
```

Nothing else changes: the model sits behind `model/SqlModelClient`, so a hosted model can be
added as one more implementation of that interface.

## Example session

Captured on 15 December 2026 against the running jar, with `--nl2sql.model=stub`, because no
Ollama model was available in the environment where this was built. The SQL, rows and numbers
below are real output from that run; only the model that produced the SQL was the offline stub.

```text
$ curl -s localhost:8099/api/ask -H "Content-Type: application/json" -d "{\"question\":\"How many students are there?\"}"
{
    "question": "How many students are there?",
    "sql": "SELECT COUNT(*) AS student_count FROM students",
    "answer": "36",
    "columns": [
        "student_count"
    ],
    "rows": [
        [
            36
        ]
    ],
    "rowCount": 1,
    "truncated": false,
    "elapsedMs": 4,
    "model": "stub"
}

$ curl -s localhost:8099/api/ask -H "Content-Type: application/json" -d "{\"question\":\"How many students are enrolled in each course?\"}"
{
    "question": "How many students are enrolled in each course?",
    "sql": "SELECT c.code, c.title, COUNT(e.id) AS enrolled FROM courses c LEFT JOIN enrollments e ON e.course_id = c.id GROUP BY c.id ORDER BY enrolled DESC",
    "answer": "14 rows.",
    "columns": [
        "code",
        "title",
        "enrolled"
    ],
    "rows": [
        [
            "CSE101",
            "Programming in C",
            36
        ],
        [
            "CSE201",
            "Data Structures",
            33
        ],
        [
            "CSE301",
            "Database Systems",
            11
        ],
        [
            "CSE302",
            "Operating Systems",
            11
        ],
        [
            "ECE201",
            "Digital Electronics",
            9
        ],
        [
            "ECE301",
            "Signals and Systems",
            9
        ],
        [
            "MEC201",
            "Thermodynamics",
            8
        ],
        [
            "CSE303",
            "Computer Networks",
            4
        ],
        [
            "IT201",
            "Web Technologies",
            4
        ],
        [
            "IT202",
            "Software Engineering",
            4
        ],
        [
            "IT301",
            "Cloud Computing",
            4
        ],
        [
            "CIV201",
            "Surveying",
            3
        ],
        [
            "EEE201",
            "Electrical Machines",
            1
        ],
        [
            "CSE401",
            "Machine Learning",
            0
        ]
    ],
    "rowCount": 14,
    "truncated": false,
    "elapsedMs": 0,
    "model": "stub"
}

$ curl -s localhost:8099/api/ask -H "Content-Type: application/json" -d "{\"question\":\"What is the weather in Hyderabad?\"}"
{
    "error": "model_unavailable",
    "message": "The offline stub only answers a few demo questions. Run the app with --nl2sql.model=ollama to ask real questions."
}
```

The third call shows what happens when the model cannot answer: the API returns `502` and says
why. With Ollama running, that same question gets a real SQL statement instead.

## API

| Method | Path | Body | Returns |
| --- | --- | --- | --- |
| POST | `/api/ask` | `{"question": "..."}` | `{question, sql, answer, columns, rows, rowCount, truncated, elapsedMs, model}` |
| GET | `/api/schema` | - | the live schema as text (`{schema: "..."}`) |

Errors: `400 bad_request` (empty question), `400 unsafe_sql` (statement rejected, includes
`rejectedSql`), `400 query_failed` (database refused the query), `502 model_unavailable` (model
not reachable or stub does not know the question).

## Tests

```bash
mvn test
```

GitHub Actions runs the same command on every push (`.github/workflows/tests.yml`, JDK 17 on
ubuntu-latest). The run on the first push of this repo was green: 38 tests, 0 failures.

38 tests, no network and no API key needed:

- `SqlGuardTest` (16) - accepts SELECT, joins, CTEs; rejects INSERT, UPDATE, DELETE, DROP, ALTER,
  CREATE, TRUNCATE, REPLACE, ATTACH, PRAGMA and stacked statements.
- `ReadOnlyDatabaseTest` (3) - SQLite itself refuses INSERT, DELETE and DROP on the app's
  connection; SELECT still works.
- `MaliciousModelTest` (5) - a model that returns destructive SQL is stopped and the data
  survives.
- `AskFlowTest` (6) - question to answer through the HTTP API with the stub, plus the schema
  endpoint and error cases.
- `QueryExecutorTest` (3) - columns, rows, row cap and truncation flag.
- `SqlTextCleanerTest` (5) - code fences, prose before the statement, trailing semicolons.

## Layout

```
src/main/java/com/aashritha/nl2sql
  api/      REST controller, request/response, error mapping
  core/     SqlGuard, SqlTextCleaner, QueryExecutor, QuestionToSqlService, answer formatting
  db/       ReadOnlyDatabase, DatabaseSeeder, SchemaProvider, script runner
  model/    SqlModelClient (interface), OllamaSqlModelClient, RuleBasedSqlModelClient (stub)
src/main/resources
  db/schema.sql, db/seed.sql    the seeded college database
  static/index.html             one-page web UI
tools/generate_seed.py          regenerates seed.sql (deterministic)
```

## Limitations

- **The Ollama path was not run.** The code compiles against Spring AI 1.1.8 and the wiring is
  the documented one, but no model was available here, so the example session uses the offline
  stub. Do not treat the Ollama path as verified until you have run it.
- One statement per question, read-only only. No writes, no schema changes, by design.
- SQLite only: the read-only layer is SQLite's `mode=ro` plus `PRAGMA query_only`.
- The answer line is deliberately plain: a single value is shown as is, anything else as a row
  count. The rows are in the response for anything more.
- No authentication. It is a local demo app, not a multi-user service.
