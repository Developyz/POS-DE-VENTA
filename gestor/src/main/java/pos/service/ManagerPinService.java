package pos.service;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import pos.repository.AppConfigRepository;

/**
 * Optional manager PIN that protects refunds, price changes, stock movements and
 * restores. Without a configured PIN every action stays allowed, as before.
 */
public class ManagerPinService {
    static final int MAX_FAILED_ATTEMPTS = 5;
    static final Duration LOCKOUT = Duration.ofSeconds(30);
    private static final int ITERATIONS = 120_000;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppConfigRepository repository;
    private final Clock clock;
    private int failedAttempts;
    private Instant lockedUntil = Instant.MIN;

    public ManagerPinService(AppConfigRepository repository) {
        this(repository, Clock.systemUTC());
    }

    ManagerPinService(AppConfigRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public boolean isConfigured() {
        return repository.findManagerPin()[0] != null;
    }

    /** Checks the PIN; throws ValidationException when it is wrong or attempts are locked. */
    public synchronized void verify(String pin) {
        Instant now = clock.instant();
        if (now.isBefore(lockedUntil)) {
            long seconds = Math.max(1, Duration.between(now, lockedUntil).toSeconds());
            throw new ValidationException("Demasiados intentos. Espera " + seconds + " segundos.");
        }
        String[] stored = repository.findManagerPin();
        if (stored[0] == null) {
            return;
        }
        if (pin != null && matches(pin, stored[0], stored[1])) {
            failedAttempts = 0;
            return;
        }
        failedAttempts++;
        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            failedAttempts = 0;
            lockedUntil = now.plus(LOCKOUT);
            throw new ValidationException("PIN incorrecto. Espera " + LOCKOUT.toSeconds() + " segundos para reintentar.");
        }
        throw new ValidationException("PIN incorrecto.");
    }

    /**
     * Sets, changes or removes the PIN. The current PIN is required when one exists.
     * An empty new PIN removes the protection.
     */
    public void change(String currentPin, String newPin, String repeatedPin) {
        if (isConfigured()) {
            verify(currentPin);
        }
        String value = newPin == null ? "" : newPin.trim();
        if (value.isEmpty()) {
            repository.saveManagerPin(null, null);
            return;
        }
        validateFormat(value);
        if (!value.equals(repeatedPin == null ? "" : repeatedPin.trim())) {
            throw new ValidationException("Los PIN nuevos no coinciden.");
        }
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        repository.saveManagerPin(HexFormat.of().formatHex(hash(value, salt)), HexFormat.of().formatHex(salt));
    }

    public static void validateFormat(String pin) {
        if (pin == null || !pin.matches("[0-9]{4,8}")) {
            throw new ValidationException("El PIN debe tener entre 4 y 8 números.");
        }
    }

    private static boolean matches(String pin, String hashHex, String saltHex) {
        byte[] expected = HexFormat.of().parseHex(hashHex);
        byte[] actual = hash(pin.trim(), HexFormat.of().parseHex(saltHex));
        return MessageDigest.isEqual(expected, actual);
    }

    private static byte[] hash(String pin, byte[] salt) {
        var spec = new PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("No se pudo procesar el PIN", exception);
        } finally {
            spec.clearPassword();
        }
    }
}
