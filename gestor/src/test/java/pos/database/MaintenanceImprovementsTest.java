package pos.database;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.LocalDate;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pos.repository.BackupRepository;
import pos.service.BackupService;

class MaintenanceImprovementsTest {
    @TempDir Path dir;

    private Path migrated() {
        Path file = dir.resolve("live.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + file, null, null).locations("classpath:db/migration").load().migrate();
        return file;
    }

    @Test void connectionsWaitForLocksAndEnforceForeignKeys() throws Exception {
        Path file = migrated();
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + file, DatabaseManager.connectionProperties());
                var statement = connection.createStatement()) {
            try (var result = statement.executeQuery("PRAGMA busy_timeout")) {
                assertTrue(result.next());
                assertEquals(DatabaseManager.BUSY_TIMEOUT_MILLIS, result.getInt(1));
            }
            try (var result = statement.executeQuery("PRAGMA foreign_keys")) {
                assertTrue(result.next());
                assertEquals(1, result.getInt(1));
            }
        }
    }

    @Test void migrationAddsPinColumnsAndDropsRedundantTicketIndex() throws Exception {
        Path file = migrated();
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + file); var statement = connection.createStatement()) {
            try (var result = statement.executeQuery("SELECT COUNT(*) FROM pragma_table_info('app_config') WHERE name IN ('manager_pin_hash','manager_pin_salt')")) {
                result.next();
                assertEquals(2, result.getInt(1));
            }
            try (var result = statement.executeQuery("SELECT COUNT(*) FROM sqlite_master WHERE type='index' AND name='idx_sale_ticket_number'")) {
                result.next();
                assertEquals(0, result.getInt(1));
            }
            statement.execute("INSERT INTO sale(ticket_number,sold_at,total_amount) VALUES('000001','2026-12-14T10:00:00',1000)");
            assertThrows(java.sql.SQLException.class, () ->
                    statement.execute("INSERT INTO sale(ticket_number,sold_at,total_amount) VALUES('000001','2026-12-14T10:01:00',1000)"));
        }
    }

    @Test void dailyAutomaticBackupIsCreatedOncePerDayAndKeepsTheNewestCopies() throws Exception {
        Path live = migrated();
        var service = new BackupService(new BackupRepository(live));
        LocalDate day = LocalDate.of(2026, 12, 1);
        assertTrue(service.createDailyAutomatic(day).isPresent());
        assertTrue(service.createDailyAutomatic(day).isEmpty());
        for (int offset = 1; offset <= BackupService.AUTOMATIC_COPIES_KEPT + 2; offset++) {
            service.createDailyAutomatic(day.plusDays(offset));
        }
        try (var files = Files.list(service.automaticFolder())) {
            var names = files.map(path -> path.getFileName().toString()).sorted().toList();
            assertEquals(BackupService.AUTOMATIC_COPIES_KEPT, names.size());
            assertEquals("pos-auto-" + day.plusDays(BackupService.AUTOMATIC_COPIES_KEPT + 2) + ".db", names.getLast());
            assertFalse(names.contains("pos-auto-" + day + ".db"));
        }
        new BackupRepository(live).inspect(service.automaticFolder().resolve("pos-auto-" + day.plusDays(3) + ".db"));
    }

    @Test void timestampsUseOneIsoFormat() {
        var value = Timestamps.format(java.time.LocalDateTime.of(2026, 12, 14, 10, 0));
        assertEquals("2026-12-14T10:00:00", value);
    }
}
