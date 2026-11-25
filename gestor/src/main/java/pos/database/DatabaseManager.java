package pos.database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.flywaydb.core.Flyway;

public final class DatabaseManager {
    private static final String DATABASE_NAME = "pos_tienda.db";
    private static final String APP_DIRECTORY_NAME = "demo";
    private static String jdbcUrl;

    private DatabaseManager() {
    }

    public static synchronized void initialize() {
        jdbcUrl = "jdbc:sqlite:" + databasePath();
        Flyway.configure()
                .dataSource(jdbcUrl, null, null)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .load()
                .migrate();
    }

    public static Connection getConnection() throws SQLException {
        if (jdbcUrl == null) {
            initialize();
        }
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (java.sql.Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    public static Path databasePath() {
        String appData = System.getenv("APPDATA");
        Path dataDirectory = appData == null
                ? Paths.get(System.getProperty("user.home"), ".local", "share", APP_DIRECTORY_NAME)
                : Paths.get(appData, APP_DIRECTORY_NAME);

        try {
            Files.createDirectories(dataDirectory);
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("No se pudo crear la carpeta de datos de la aplicación", exception);
        }

        return dataDirectory.resolve(DATABASE_NAME);
    }

    public static String getJdbcUrl() {
        return jdbcUrl;
    }
}
