package pos.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import pos.repository.AppConfigRepository;

class ManagerPinServiceTest {
    /** In-memory stand-in for the app_config row. */
    private static final class MemoryRepository extends AppConfigRepository {
        String hash;
        String salt;
        @Override public String[] findManagerPin() {return new String[] {hash, salt};}
        @Override public void saveManagerPin(String hash, String salt) {this.hash = hash; this.salt = salt;}
    }

    private static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-14T12:00:00Z");
        @Override public java.time.ZoneId getZone() {return ZoneOffset.UTC;}
        @Override public Clock withZone(java.time.ZoneId zone) {return this;}
        @Override public Instant instant() {return now;}
    }

    @Test void withoutPinEveryActionIsAllowed() {
        var service = new ManagerPinService(new MemoryRepository());
        assertFalse(service.isConfigured());
        assertDoesNotThrow(() -> service.verify(null));
    }

    @Test void pinIsStoredHashedAndVerified() {
        var repository = new MemoryRepository();
        var service = new ManagerPinService(repository);
        service.change(null, "4321", "4321");
        assertTrue(service.isConfigured());
        assertNotEquals("4321", repository.hash);
        assertEquals(64, repository.hash.length());
        assertDoesNotThrow(() -> service.verify("4321"));
        assertThrows(ValidationException.class, () -> service.verify("1234"));
    }

    @Test void changingOrRemovingRequiresCurrentPin() {
        var repository = new MemoryRepository();
        var service = new ManagerPinService(repository);
        service.change(null, "4321", "4321");
        assertThrows(ValidationException.class, () -> service.change("0000", "5555", "5555"));
        service.change("4321", "5555", "5555");
        assertDoesNotThrow(() -> service.verify("5555"));
        service.change("5555", "", "");
        assertFalse(service.isConfigured());
    }

    @Test void invalidOrMismatchedPinIsRejected() {
        var service = new ManagerPinService(new MemoryRepository());
        assertThrows(ValidationException.class, () -> service.change(null, "12", "12"));
        assertThrows(ValidationException.class, () -> service.change(null, "12ab", "12ab"));
        assertThrows(ValidationException.class, () -> service.change(null, "123456789", "123456789"));
        assertThrows(ValidationException.class, () -> service.change(null, "1234", "1235"));
        assertFalse(service.isConfigured());
    }

    @Test void repeatedFailuresLockAttemptsForAWhile() {
        var clock = new MutableClock();
        var service = new ManagerPinService(new MemoryRepository(), clock);
        service.change(null, "4321", "4321");
        for (int attempt = 0; attempt < ManagerPinService.MAX_FAILED_ATTEMPTS; attempt++) {
            assertThrows(ValidationException.class, () -> service.verify("0000"));
        }
        var locked = assertThrows(ValidationException.class, () -> service.verify("4321"));
        assertTrue(locked.getMessage().startsWith("Demasiados intentos"));
        clock.now = clock.now.plus(ManagerPinService.LOCKOUT).plus(Duration.ofSeconds(1));
        assertDoesNotThrow(() -> service.verify("4321"));
    }
}
