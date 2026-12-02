package pos.service;
import java.nio.file.Path;
import pos.database.DatabaseManager;
import pos.model.BackupInfo;
import pos.repository.BackupRepository;
public final class BackupService {
    private final BackupRepository repository;
    public BackupService() {this(new BackupRepository(DatabaseManager.databasePath()));}
    public BackupService(BackupRepository repository) {this.repository=repository;}
    public BackupInfo create(Path destination) {return repository.create(destination);}
    public BackupInfo inspect(Path file) {return repository.inspect(file);}
    public BackupInfo prepareRestore(BackupInfo approved) {return repository.prepareRestore(approved.file(),approved.sha256());}
    public BackupInfo prepareRestore(Path file) {return repository.prepareRestore(file);}
}
