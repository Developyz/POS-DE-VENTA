package pos.database;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Single text format for every timestamp stored in SQLite (local time, ISO-8601). */
public final class Timestamps {
    private Timestamps() {
    }

    public static String now() {
        return format(LocalDateTime.now());
    }

    public static String format(LocalDateTime value) {
        return value.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }
}
