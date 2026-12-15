package com.aashritha.nl2sql.model;

/**
 * The one thing this app needs from a language model: turn a question plus a schema
 * description into SQL text. Swapping the implementation (Ollama, a hosted model, a
 * deterministic stub) is the whole point of this interface.
 */
@FunctionalInterface
public interface SqlModelClient {

    /**
     * @param question the user's question in plain English
     * @param schema   a plain-text description of the tables and columns
     * @return raw model output; it may contain prose or code fences, the caller cleans it
     */
    String generateSql(String question, String schema);

    /** Short name shown in API responses and logs. */
    default String name() {
        return getClass().getSimpleName();
    }
}
