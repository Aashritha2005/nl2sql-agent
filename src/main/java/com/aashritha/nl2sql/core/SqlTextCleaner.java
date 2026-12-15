package com.aashritha.nl2sql.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Models wrap SQL in markdown fences or add a sentence before it. This keeps the statement
 * and drops the rest, so the guard sees real SQL. It never rewrites the SQL itself.
 */
public final class SqlTextCleaner {

    private static final Pattern FIRST_SQL_KEYWORD = Pattern.compile("(?is)\\b(select|with)\\b");

    private SqlTextCleaner() {
    }

    public static String clean(String raw) {
        if (raw == null) {
            return "";
        }
        String text = raw.trim();
        text = text.replaceAll("(?is)^```[a-z0-9]*\\s*", "");
        text = text.replaceAll("(?is)\\s*```$", "");
        text = text.replaceAll("(?is)^sql\\s*:\\s*", "");

        Matcher matcher = FIRST_SQL_KEYWORD.matcher(text);
        if (matcher.find()) {
            text = text.substring(matcher.start());
        }
        text = text.replaceAll("(?s)\\s*```$", "");
        return text.replaceAll(";\\s*$", "").trim();
    }
}
