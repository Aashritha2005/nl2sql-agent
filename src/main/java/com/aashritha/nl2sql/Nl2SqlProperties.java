package com.aashritha.nl2sql;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nl2sql")
public class Nl2SqlProperties {

    /** Which model implementation to use: "ollama" (local model) or "stub" (offline, no model). */
    private String model = "ollama";

    private final Db db = new Db();
    private final Query query = new Query();

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Db getDb() {
        return db;
    }

    public Query getQuery() {
        return query;
    }

    public static class Db {

        /** SQLite file. Created and seeded on first start if it does not exist. */
        private String path = "./data/college.db";

        /** Delete and reseed the database on every start. */
        private boolean resetOnStart = false;

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }

        public boolean isResetOnStart() {
            return resetOnStart;
        }

        public void setResetOnStart(boolean resetOnStart) {
            this.resetOnStart = resetOnStart;
        }
    }

    public static class Query {

        /** Rows returned at most; a result is marked truncated when there are more. */
        private int maxRows = 200;

        /** Seconds a single query may run. */
        private int timeoutSeconds = 5;

        public int getMaxRows() {
            return maxRows;
        }

        public void setMaxRows(int maxRows) {
            this.maxRows = maxRows;
        }

        public int getTimeoutSeconds() {
            return timeoutSeconds;
        }

        public void setTimeoutSeconds(int timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
        }
    }
}
