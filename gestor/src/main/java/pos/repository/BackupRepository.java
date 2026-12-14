package pos.repository;

import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.sqlite.SQLiteConfig;
import org.flywaydb.core.Flyway;
import pos.model.BackupInfo;

/** SQLite snapshots and recovery; no live database file is replaced from the UI. */
public final class BackupRepository {
    private final Path live;
    public BackupRepository(Path live) {this.live=live.toAbsolutePath().normalize();}
    public Path pendingPath() {return live.resolveSibling("pending-restore.db");}
    /** Daily copies made by the system itself, next to the safety copies taken before a restore. */
    public Path automaticFolder() {return live.resolveSibling("backups").resolve("automaticos");}
    private static Connection connect(Path file,boolean readOnly) throws SQLException {
        var config=new SQLiteConfig();config.setReadOnly(readOnly);config.setBusyTimeout(5000);
        return DriverManager.getConnection("jdbc:sqlite:"+file,config.toProperties());
    }
    public BackupInfo inspect(Path source) {
        Path file=source.toAbsolutePath().normalize();
        try {
            if(!Files.isRegularFile(file) || Files.size(file)<100) throw new RepositoryException("El archivo no es un respaldo válido.");
            String fingerprint=checksum(file);
            try(var c=connect(file,true);var statement=c.createStatement()) {
                try(var result=statement.executeQuery("PRAGMA quick_check")) {
                    if(!result.next() || !"ok".equals(result.getString(1))) throw new RepositoryException("El respaldo tiene errores de integridad.");
                }
                try(var result=statement.executeQuery("PRAGMA foreign_key_check")) {
                    if(result.next()) throw new RepositoryException("El respaldo contiene relaciones de datos inválidas.");
                }
                for(String table:List.of("category","product","sale","sale_detail","sale_payment","refund","refund_detail","refund_payment","app_config","print_attempt","flyway_schema_history")) {
                    try(var check=c.prepareStatement("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?")) {
                        check.setString(1,table);try(var result=check.executeQuery()) {
                            if(!result.next()) throw new RepositoryException("Este archivo no es un respaldo compatible del POS.");
                        }
                    }
                }
                try(var result=statement.executeQuery("SELECT type,script,success,version FROM flyway_schema_history")) {
                    while(result.next()) {
                        String type=result.getString(1),script=result.getString(2);
                        if(!result.getBoolean(3) || !("BASELINE".equals(type) && Integer.parseInt(result.getString(4))<=4 || "SQL".equals(type) && script.matches("V[0-9]+__[A-Za-z0-9_]+\\.sql") && BackupRepository.class.getResource("/db/migration/"+script)!=null))
                            throw new RepositoryException("La versión del respaldo no es compatible con este sistema.");
                    }
                }
                validateColumns(statement);
                if(!fingerprint.equals(checksum(file))) throw new RepositoryException("El archivo cambió durante la lectura. Vuelve a elegirlo.");
                return new BackupInfo(file,count(statement,"product"),count(statement,"sale"),count(statement,"refund"),Files.getLastModifiedTime(file).toInstant(),fingerprint);
            }
        } catch(RepositoryException e) {throw e;}
        catch(Exception e) {throw new RepositoryException("No se pudo validar el respaldo. Elige una copia creada por el POS.",e);}
    }
    private static String checksum(Path file) throws Exception {
        var digest=java.security.MessageDigest.getInstance("SHA-256");
        try(var input=new java.security.DigestInputStream(Files.newInputStream(file),digest)) {input.transferTo(java.io.OutputStream.nullOutputStream());}
        return HexFormat.of().formatHex(digest.digest());
    }
    private static void validateColumns(Statement statement) throws SQLException {
        for(String query:List.of(
                "SELECT id,name,active FROM category LIMIT 0",
                "SELECT id,category_id,name,sale_unit,unit_price,price_per_kg,active FROM product LIMIT 0",
                "SELECT id,ticket_number,sold_at,total_amount,status FROM sale LIMIT 0",
                "SELECT id,sale_id,product_id,product_name,category_name,sale_unit,quantity,grams,applied_unit_price,applied_price_per_kg,line_total FROM sale_detail LIMIT 0",
                "SELECT id,sale_id,method,applied_amount,tendered_amount,change_amount FROM sale_payment LIMIT 0",
                "SELECT id,sale_id,refunded_at,reason,total_amount FROM refund LIMIT 0",
                "SELECT id,refund_id,sale_detail_id,quantity,grams,refund_amount FROM refund_detail LIMIT 0",
                "SELECT id,refund_id,method,applied_amount,transfer_reference FROM refund_payment LIMIT 0",
                "SELECT id,store_name,store_address,store_phone,ticket_footer,printer_name,paper_width_mm,theme,updated_at FROM app_config LIMIT 0",
                "SELECT id,sale_id,attempted_at,printer_name,paper_width_mm,status,error_message FROM print_attempt LIMIT 0")) {
            try(var ignored=statement.executeQuery(query)) { }
        }
        boolean appearance=false,stock=false;
        try(var rows=statement.executeQuery("SELECT version FROM flyway_schema_history WHERE success=1")) {
            while(rows.next()) {String version=rows.getString(1);if(version!=null) {appearance|=Integer.parseInt(version)>=3;stock|=Integer.parseInt(version)>=4;}}
        }
        if(appearance) try(var ignored=statement.executeQuery("SELECT icon_key,color_hex FROM category LIMIT 0")) { }
        if(stock) {
            try(var ignored=statement.executeQuery("SELECT stock_amount FROM product LIMIT 0")) { }
            try(var ignored=statement.executeQuery("SELECT restock FROM refund_detail LIMIT 0")) { }
            try(var ignored=statement.executeQuery("SELECT id,product_id,occurred_at,sale_unit,movement_type,delta,balance,reason,sale_id,refund_id FROM stock_movement LIMIT 0")) { }
        }
    }
    private static long count(Statement s,String table) throws SQLException {
        try(var result=s.executeQuery("SELECT COUNT(*) FROM "+table)) {result.next();return result.getLong(1);}
    }
    public BackupInfo create(Path destination) {
        Path target=destination.toAbsolutePath().normalize();Path temporary=null;
        try {
            if(!Files.isRegularFile(live)) throw new RepositoryException("No se encontró la base de datos actual.");
            if(Files.exists(target)) throw new RepositoryException("El archivo ya existe. Elige un nombre nuevo para conservar ambas copias.");
            if(target.getParent()==null || !Files.isDirectory(target.getParent())) throw new RepositoryException("La carpeta elegida no está disponible.");
            temporary=Files.createTempFile(target.getParent(),"pos-snapshot-",".db");
            try(var c=connect(live,false);var statement=c.prepareStatement("VACUUM INTO ?")) {statement.setString(1,temporary.toString());statement.execute();}
            inspect(temporary);
            Files.move(temporary,target,StandardCopyOption.ATOMIC_MOVE);
            return inspect(target);
        } catch(RepositoryException e) {throw e;}
        catch(Exception e) {throw new RepositoryException("No se pudo guardar el respaldo. Los datos actuales se conservaron.",e);}
        finally {if(temporary!=null) try {Files.deleteIfExists(temporary);} catch(java.io.IOException ignored) {}}
    }
    public BackupInfo prepareRestore(Path source) {return prepareRestore(source,null);}
    public BackupInfo prepareRestore(Path source,String expectedChecksum) {
        Path temporary=null;
        try {
            Path file=source.toAbsolutePath().normalize();
            if(Files.exists(live) && Files.isSameFile(file,live)) throw new RepositoryException("Elige una copia de respaldo, no la base de datos que está en uso.");
            if(Files.exists(pendingPath())) throw new RepositoryException("Ya hay una restauración preparada. Cierra y vuelve a abrir el sistema.");
            Path wal=file.resolveSibling(file.getFileName()+"-wal");
            if(Files.exists(wal) && Files.size(wal)>0) throw new RepositoryException("Elige un respaldo exportado; ese archivo parece una base en uso.");
            inspect(file);
            temporary=Files.createTempFile(live.getParent(),"restore-check-",".db");Files.copy(file,temporary,StandardCopyOption.REPLACE_EXISTING);
            if(expectedChecksum!=null && !expectedChecksum.equals(checksum(temporary))) throw new RepositoryException("El respaldo cambió desde la revisión. Vuelve a elegirlo antes de restaurar.");
            inspect(temporary);
            Flyway.configure().dataSource("jdbc:sqlite:"+temporary,null,null).locations("classpath:db/migration").load().migrate();
            inspect(temporary);
            Files.move(temporary,pendingPath(),StandardCopyOption.ATOMIC_MOVE);
            return inspect(pendingPath());
        } catch(RepositoryException e) {throw e;}
        catch(Exception e) {throw new RepositoryException("No se pudo preparar la restauración. Los datos actuales no cambiaron.",e);}
        finally {if(temporary!=null) try {Files.deleteIfExists(temporary);} catch(java.io.IOException ignored) {}}
    }
    public String applyPendingRestore() {
        if(!Files.exists(pendingPath())) return null;
        try {
            inspect(pendingPath());
            // Prepared files are migrated and validated again before any replacement.
            Flyway.configure().dataSource("jdbc:sqlite:"+pendingPath(),null,null).locations("classpath:db/migration").load().migrate();
            inspect(pendingPath());
            Path safety=null;
            if(!Files.exists(live) && (Files.exists(live.resolveSibling(live.getFileName()+"-wal")) || Files.exists(live.resolveSibling(live.getFileName()+"-shm"))))
                throw new RepositoryException("Hay archivos residuales de la base anterior. No se reemplazaron los datos.");
            if(Files.exists(live)) {
                try(var c=connect(live,false);var statement=c.createStatement()) {
                    try(var result=statement.executeQuery("PRAGMA wal_checkpoint(TRUNCATE)")) {if(result.next() && result.getInt(1)!=0) throw new RepositoryException("Otra conexión está usando los datos actuales.");}
                    try(var result=statement.executeQuery("PRAGMA journal_mode=DELETE")) {if(!result.next() || !"delete".equalsIgnoreCase(result.getString(1))) throw new RepositoryException("No se pudo cerrar el registro de la base actual.");}
                }
                Path folder=live.resolveSibling("backups");Files.createDirectories(folder);
                safety=folder.resolve("before-restore-"+UUID.randomUUID()+".db");create(safety);
                Path wal=live.resolveSibling(live.getFileName()+"-wal");
                if(Files.exists(wal) && Files.size(wal)>0) throw new RepositoryException("La base actual todavía tiene cambios pendientes de consolidar.");
            }
            Files.move(pendingPath(),live,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            return "Respaldo restaurado."+(safety==null?"":" Copia anterior: "+safety);
        } catch(Exception e) {
            try {Files.move(pendingPath(),live.resolveSibling("restore-rejected-"+UUID.randomUUID()+".db"),StandardCopyOption.ATOMIC_MOVE);}
            catch(Exception quarantine) {throw new RepositoryException("No se pudo completar ni cancelar la restauración pendiente.",quarantine);}
            return "No se restauró el respaldo. Se conservaron los datos anteriores. Revisa el archivo desde Respaldos.";
        }
    }
}
