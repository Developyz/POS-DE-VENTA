package pos.database;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.sql.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import pos.repository.*;

class BackupIntegrationTest {
    @TempDir Path dir;
    private Path database(String name,String version) {
        Path file=dir.resolve(name);
        var config=Flyway.configure().dataSource("jdbc:sqlite:"+file,null,null).locations("classpath:db/migration");
        if(version!=null) config.target(version);
        config.load().migrate();return file;
    }
    private void sql(Path file,String... commands) throws Exception {
        try(var c=DriverManager.getConnection("jdbc:sqlite:"+file);var s=c.createStatement()) {for(String command:commands)s.execute(command);}
    }
    private long value(Path file,String sql) throws Exception {
        try(var c=DriverManager.getConnection("jdbc:sqlite:"+file);var s=c.createStatement();var r=s.executeQuery(sql)) {assertTrue(r.next());return r.getLong(1);}
    }
    private void seed(Path file) throws Exception {
        sql(file,
            "INSERT INTO product(id,category_id,name,sale_unit,unit_price,stock_amount) VALUES(1,1,'Yogur', 'UNIT',3500,9)",
            "INSERT INTO sale(id,ticket_number,sold_at,total_amount) VALUES(1,'000001','2026-11-29T10:00:00',7000)",
            "INSERT INTO sale_detail(id,sale_id,product_id,product_name,category_name,sale_unit,quantity,applied_unit_price,line_total) VALUES(1,1,1,'Yogur','Postres','UNIT',2,3500,7000)",
            "INSERT INTO sale_payment(sale_id,method,applied_amount,tendered_amount,change_amount) VALUES(1,'CASH',7000,10000,3000)",
            "INSERT INTO refund(id,sale_id,refunded_at,reason,total_amount) VALUES(1,1,'2026-11-29T11:00:00','Apto',3500)",
            "INSERT INTO refund_detail(refund_id,sale_detail_id,quantity,refund_amount,restock) VALUES(1,1,1,3500,1)",
            "INSERT INTO refund_payment(refund_id,method,applied_amount) VALUES(1,'CASH',3500)",
            "INSERT INTO stock_movement(product_id,occurred_at,sale_unit,movement_type,delta,balance,reason,refund_id) VALUES(1,'2026-11-29T11:00:00','UNIT','REFUND',1,9,'Apto',1)");
    }
    @Test void snapshotIncludesCommittedMoneyStockAndConfigurationWithoutChangingSource() throws Exception {
        Path live=database("live.db",null);seed(live);var repository=new BackupRepository(live);
        byte[] before=Files.readAllBytes(live);Path file=dir.resolve("snapshot.db");var info=repository.create(file);
        assertArrayEquals(before,Files.readAllBytes(live));assertEquals(1,info.products());assertEquals(1,info.sales());assertEquals(1,info.refunds());
        assertEquals(7000,value(file,"SELECT total_amount FROM sale"));assertEquals(3000,value(file,"SELECT change_amount FROM sale_payment"));
        assertEquals(3500,value(file,"SELECT refund_amount FROM refund_detail"));assertEquals(9,value(file,"SELECT stock_amount FROM product"));
        assertEquals(1,value(file,"SELECT COUNT(*) FROM stock_movement"));assertEquals(58,value(file,"SELECT paper_width_mm FROM app_config"));
        assertThrows(RepositoryException.class,()->repository.create(file));assertThrows(RepositoryException.class,()->repository.prepareRestore(live));
    }
    @Test void restorationIsDeferredAndKeepsPreviousDatabaseAsRecoverableSnapshot() throws Exception {
        Path live=database("live.db",null);seed(live);var repository=new BackupRepository(live);Path copy=dir.resolve("snapshot.db");repository.create(copy);
        sql(live,"UPDATE product SET stock_amount=3,unit_price=9000");byte[] before=Files.readAllBytes(live);
        repository.prepareRestore(copy);assertArrayEquals(before,Files.readAllBytes(live));assertTrue(Files.exists(repository.pendingPath()));
        assertTrue(repository.applyPendingRestore().startsWith("Respaldo restaurado"));assertFalse(Files.exists(repository.pendingPath()));
        assertEquals(9,value(live,"SELECT stock_amount FROM product"));assertEquals(3500,value(live,"SELECT unit_price FROM product"));
        try(var files=Files.list(dir.resolve("backups"))) {var saved=files.toList();assertEquals(1,saved.size());assertEquals(3,value(saved.getFirst(),"SELECT stock_amount FROM product"));assertEquals(9000,value(saved.getFirst(),"SELECT unit_price FROM product"));repository.inspect(saved.getFirst());}
        assertNull(repository.applyPendingRestore());
    }
    @Test void olderCompatibleCopyIsMigratedOnlyInPreparedFile() throws Exception {
        Path live=database("live.db",null),older=database("older.db","3");var repository=new BackupRepository(live);byte[] original=Files.readAllBytes(older);
        repository.prepareRestore(older);assertArrayEquals(original,Files.readAllBytes(older));
        assertEquals(1,value(repository.pendingPath(),"SELECT COUNT(*) FROM pragma_table_info('product') WHERE name='stock_amount'"));
        assertTrue(repository.applyPendingRestore().startsWith("Respaldo restaurado"));repository.inspect(live);
    }
    @Test void corruptWrongAndFutureCopiesAreRejectedWithoutChangingLive() throws Exception {
        Path live=database("live.db",null);var repository=new BackupRepository(live);byte[] before=Files.readAllBytes(live);
        Path corrupt=dir.resolve("bad.db");Files.writeString(corrupt,"not sqlite".repeat(20));assertThrows(RepositoryException.class,()->repository.prepareRestore(corrupt));
        Path wrong=dir.resolve("wrong.db");sql(wrong,"CREATE TABLE something(id INTEGER)");assertThrows(RepositoryException.class,()->repository.inspect(wrong));
        Path future=database("future.db",null);sql(future,"UPDATE flyway_schema_history SET script='V99__future.sql' WHERE version='4'");assertThrows(RepositoryException.class,()->repository.prepareRestore(future));
        assertArrayEquals(before,Files.readAllBytes(live));assertFalse(Files.exists(repository.pendingPath()));
    }
    @Test void damagedPendingCopyIsQuarantinedAndLiveIsPreserved() throws Exception {
        Path live=database("live.db",null);seed(live);var repository=new BackupRepository(live);byte[] before=Files.readAllBytes(live);
        Files.writeString(repository.pendingPath(),"broken");assertTrue(repository.applyPendingRestore().startsWith("No se restauró"));assertArrayEquals(before,Files.readAllBytes(live));assertFalse(Files.exists(repository.pendingPath()));
        try(var files=Files.list(dir)) {assertTrue(files.anyMatch(f->f.getFileName().toString().startsWith("restore-rejected-")));}
    }
    @Test void snapshotIncludesWalCommitsWhileAnotherConnectionRemainsOpen() throws Exception {
        Path live=database("live.db",null);seed(live);var repository=new BackupRepository(live);
        try(var c=DriverManager.getConnection("jdbc:sqlite:"+live);var s=c.createStatement()) {
            s.execute("PRAGMA journal_mode=WAL");s.execute("PRAGMA wal_autocheckpoint=0");s.execute("UPDATE product SET stock_amount=13");
            Path file=dir.resolve("wal-snapshot.db");repository.create(file);assertEquals(13,value(file,"SELECT stock_amount FROM product"));
            assertThrows(RepositoryException.class,()->new BackupRepository(dir.resolve("other.db")).prepareRestore(live));
        }
    }
    @Test void missingStockTableMustBeRejectedBeforeRestoration() throws Exception {
        Path live=database("live.db",null),broken=database("broken.db",null);var repository=new BackupRepository(live);sql(broken,"DROP TABLE stock_movement");
        assertThrows(RepositoryException.class,()->repository.prepareRestore(broken));assertFalse(Files.exists(repository.pendingPath()));
    }
    @Test void orphanWalMustPreventInstallationEvenWithoutMainFile() throws Exception {
        Path live=dir.resolve("absent.db"),copy=database("source.db",null);var repository=new BackupRepository(live);repository.prepareRestore(copy);
        Files.writeString(dir.resolve("absent.db-wal"),"old wal bytes");
        assertTrue(repository.applyPendingRestore().startsWith("No se restauró"));assertFalse(Files.exists(live));
    }
    @Test void changedCopyRequiresNewApproval() throws Exception {
        Path live=database("live.db",null);seed(live);var repository=new BackupRepository(live);Path copy=dir.resolve("copy.db");var approved=repository.create(copy);
        sql(copy,"UPDATE product SET unit_price=9999");
        assertThrows(RepositoryException.class,()->repository.prepareRestore(copy,approved.sha256()));assertFalse(Files.exists(repository.pendingPath()));
        assertEquals(3500,value(live,"SELECT unit_price FROM product"));
    }
}
