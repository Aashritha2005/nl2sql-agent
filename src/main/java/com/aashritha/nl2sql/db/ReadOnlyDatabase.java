package com.aashritha.nl2sql.db;

import com.aashritha.nl2sql.Nl2SqlProperties;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import org.springframework.stereotype.Component;

/**
 * Second line of defence. Every question runs on a connection opened in SQLite read-only
 * mode with PRAGMA query_only=ON, so a write that somehow gets past the guard fails in the
 * database instead of changing data.
 */
@Component
public class ReadOnlyDatabase {

    private final Path dbFile;
    private final String jdbcUrl;

    public ReadOnlyDatabase(Nl2SqlProperties properties) {
        this.dbFile = Paths.get(properties.getDb().getPath()).toAbsolutePath().normalize();
        this.jdbcUrl = "jdbc:sqlite:file:" + dbFile + "?mode=ro";
    }

    public Path file() {
        return dbFile;
    }

    public String jdbcUrl() {
        return jdbcUrl;
    }

    public Connection open() throws SQLException {
        // mode=ro in the URL makes SQLite itself open the file read-only; PRAGMA query_only is
        // a second lock on the same connection. JDBC's Connection.setReadOnly cannot be used
        // here: the SQLite driver refuses to change that flag after the connection is open.
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA query_only = ON");
        }
        return connection;
    }
}
