package pos.model;
import java.nio.file.Path;
import java.time.Instant;
public record BackupInfo(Path file,long products,long sales,long refunds,Instant modified,String sha256) { }
