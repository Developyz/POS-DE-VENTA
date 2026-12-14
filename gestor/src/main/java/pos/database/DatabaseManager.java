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
    static final int BUSY_TIMEOUT_MILLIS = 5000;
    private static String jdbcUrl;
    private static java.nio.channels.FileChannel processLockChannel;
    private static java.nio.channels.FileLock processLock;
    private static String recoveryNotice;
    public static synchronized String takeRecoveryNotice() {String value=recoveryNotice;recoveryNotice=null;return value;}
    private static void lockDatabase(Path file) {
        if(processLock!=null && processLock.isValid()) return;
        try {
            processLockChannel=java.nio.channels.FileChannel.open(file.resolveSibling("pos.lock"),java.nio.file.StandardOpenOption.CREATE,java.nio.file.StandardOpenOption.WRITE);
            processLock=processLockChannel.tryLock();
            if(processLock==null) {processLockChannel.close();throw new IllegalStateException("El sistema ya está abierto. Cierra la otra instancia antes de continuar.");}
        } catch(java.io.IOException|java.nio.channels.OverlappingFileLockException e) {throw new IllegalStateException("No se pudo obtener acceso exclusivo a los datos del POS.",e);}
    }

    private DatabaseManager() {
    }

    public static synchronized void initialize() {
        Path database=databasePath();
        if(jdbcUrl==null) {
            lockDatabase(database);
            recoveryNotice=new pos.repository.BackupRepository(database).applyPendingRestore();
        }
        jdbcUrl = "jdbc:sqlite:" + database;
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
        return DriverManager.getConnection(jdbcUrl, connectionProperties());
    }

    /**
     * Every connection enforces foreign keys and waits for short locks instead of
     * failing immediately when a background read overlaps a write.
     */
    static java.util.Properties connectionProperties() {
        var config = new org.sqlite.SQLiteConfig();
        config.enforceForeignKeys(true);
        config.setBusyTimeout(BUSY_TIMEOUT_MILLIS);
        return config.toProperties();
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

    /** Folder that holds the database, logs and automatic backups. */
    public static Path dataDirectory() {
        return databasePath().getParent();
    }

    public static String getJdbcUrl() {
        return jdbcUrl;
    }
}
