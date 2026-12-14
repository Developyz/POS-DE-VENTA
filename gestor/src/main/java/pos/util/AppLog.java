package pos.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Rotating error log in the user's data folder, so failures at the counter can be
 * diagnosed after the dialog that reported them is closed.
 */
public final class AppLog {
    public static final String LOGGER_NAME = "pos";
    private static final int FILE_LIMIT_BYTES = 1_000_000;
    private static final int FILE_COUNT = 5;
    private static final Logger LOGGER = Logger.getLogger(LOGGER_NAME);
    private static FileHandler handler;

    private AppLog() {
    }

    /** Starts writing {@code logs/pos-N.log}; never stops the application if it fails. */
    public static synchronized void install(Path dataDirectory) {
        if (handler != null) {
            return;
        }
        try {
            Path folder = Files.createDirectories(dataDirectory.resolve("logs"));
            var file = new FileHandler(folder.resolve("pos-%g.log").toString(), FILE_LIMIT_BYTES, FILE_COUNT, true);
            file.setEncoding("UTF-8");
            file.setFormatter(new LineFormatter());
            file.setLevel(Level.INFO);
            LOGGER.addHandler(file);
            LOGGER.setLevel(Level.INFO);
            handler = file;
            Thread.setDefaultUncaughtExceptionHandler((thread, error) ->
                    LOGGER.log(Level.SEVERE, "Error no controlado en el hilo " + thread.getName(), error));
            LOGGER.info("Inicio del sistema");
        } catch (IOException | RuntimeException exception) {
            LOGGER.log(Level.WARNING, "No se pudo abrir el registro de errores", exception);
        }
    }

    public static void error(String message, Throwable cause) {
        LOGGER.log(Level.SEVERE, message, cause);
    }

    public static void warning(String message, Throwable cause) {
        LOGGER.log(Level.WARNING, message, cause);
    }

    public static void info(String message) {
        LOGGER.info(message);
    }

    private static final class LineFormatter extends SimpleFormatter {
        @Override
        public String format(LogRecord record) {
            var text = new StringBuilder()
                    .append(java.time.LocalDateTime.now().withNano(0)).append(' ')
                    .append(record.getLevel().getName()).append(' ')
                    .append(formatMessage(record)).append(System.lineSeparator());
            if (record.getThrown() != null) {
                var trace = new java.io.StringWriter();
                record.getThrown().printStackTrace(new java.io.PrintWriter(trace));
                text.append(trace);
            }
            return text.toString();
        }
    }
}
