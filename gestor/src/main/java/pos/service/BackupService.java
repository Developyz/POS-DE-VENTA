package pos.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import pos.database.DatabaseManager;
import pos.model.BackupInfo;
import pos.repository.BackupRepository;

public final class BackupService {
    /** Number of daily automatic copies kept; older ones are deleted. */
    public static final int AUTOMATIC_COPIES_KEPT = 14;
    private static final String AUTOMATIC_PREFIX = "pos-auto-";

    private final BackupRepository repository;

    public BackupService() {this(new BackupRepository(DatabaseManager.databasePath()));}
    public BackupService(BackupRepository repository) {this.repository=repository;}
    public BackupInfo create(Path destination) {return repository.create(destination);}
    public BackupInfo inspect(Path file) {return repository.inspect(file);}
    public BackupInfo prepareRestore(BackupInfo approved) {return repository.prepareRestore(approved.file(),approved.sha256());}
    public BackupInfo prepareRestore(Path file) {return repository.prepareRestore(file);}

    /**
     * Creates today's automatic copy if it does not exist yet and keeps only the
     * newest {@link #AUTOMATIC_COPIES_KEPT} copies. Returns the copy created, if any.
     */
    public Optional<BackupInfo> createDailyAutomatic(LocalDate today) {
        Path folder = repository.automaticFolder();
        try {
            Files.createDirectories(folder);
        } catch (IOException exception) {
            throw new pos.repository.RepositoryException("No se pudo crear la carpeta de respaldos automáticos.", exception);
        }
        Path target = folder.resolve(AUTOMATIC_PREFIX + today + ".db");
        Optional<BackupInfo> created = Optional.empty();
        if (!Files.exists(target)) {
            created = Optional.of(repository.create(target));
        }
        pruneAutomatic(folder);
        return created;
    }

    public Path automaticFolder() {return repository.automaticFolder();}

    private static void pruneAutomatic(Path folder) {
        List<Path> copies;
        try (Stream<Path> files = Files.list(folder)) {
            copies = files.filter(file -> {
                        String name = file.getFileName().toString();
                        return name.startsWith(AUTOMATIC_PREFIX) && name.endsWith(".db");
                    })
                    .sorted()
                    .toList();
        } catch (IOException exception) {
            pos.util.AppLog.warning("No se pudieron listar los respaldos automáticos", exception);
            return;
        }
        for (int index = 0; index < copies.size() - AUTOMATIC_COPIES_KEPT; index++) {
            try {
                Files.deleteIfExists(copies.get(index));
            } catch (IOException exception) {
                pos.util.AppLog.warning("No se pudo borrar un respaldo automático antiguo", exception);
            }
        }
    }
}
