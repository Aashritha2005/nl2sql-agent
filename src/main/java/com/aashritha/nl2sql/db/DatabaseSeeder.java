package com.aashritha.nl2sql.db;

import com.aashritha.nl2sql.Nl2SqlProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates and seeds the SQLite file on first start. This is the only code that opens the
 * database writable; it runs once, before the app serves requests.
 */
@Component
public class DatabaseSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    private final Nl2SqlProperties properties;

    public DatabaseSeeder(Nl2SqlProperties properties) {
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        seedIfNeeded();
    }

    public void seedIfNeeded() throws SQLException, IOException {
        Path dbFile = Path.of(properties.getDb().getPath()).toAbsolutePath().normalize();
        if (Files.exists(dbFile)) {
            if (!properties.getDb().isResetOnStart()) {
                log.info("Using existing database at {}", dbFile);
                return;
            }
            Files.delete(dbFile);
        }
        Path parent = dbFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        log.info("Creating and seeding database at {}", dbFile);
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile)) {
            connection.setAutoCommit(true);
            SqlScriptRunner.run(connection, "/db/schema.sql");
            SqlScriptRunner.run(connection, "/db/seed.sql");
            log.info("Seeded {} students, {} courses, {} enrollments",
                    count(connection, "students"), count(connection, "courses"), count(connection, "enrollments"));
        }
    }

    private int count(Connection connection, String table) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
