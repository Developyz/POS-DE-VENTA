package pos.database;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import pos.model.*;
import pos.repository.*;
import pos.service.*;

class StockIntegrationTest {
    private final ProductRepository repository=new ProductRepository();
    private final ProductService products=new ProductService(repository,new CategoryRepository());
    private final StockService stock=new StockService(new StockRepository());
    private final SaleService sales=new SaleService(new SaleRepository());
    private final RefundService refunds=new RefundService(new RefundRepository());
    @BeforeAll static void initialize() {DatabaseManager.initialize();}
    private Product product(SaleUnit unit,Long amount) {
        long category=new CategoryRepository().findAllActive().getFirst().id();
        return products.createProduct(new Product(0,category,"Stock test "+System.nanoTime(),unit,
                unit==SaleUnit.UNIT?BigDecimal.valueOf(1000):null,unit==SaleUnit.WEIGHT?BigDecimal.valueOf(10000):null,true,amount));
    }
    private long sell(Product p,int amount) {
        long total=p.saleUnit()==SaleUnit.UNIT?1000L*amount:10L*amount;
        return sales.createSale(List.of(new SaleDetail(p.id(),p.saleUnit()==SaleUnit.UNIT?amount:null,p.saleUnit()==SaleUnit.WEIGHT?amount:null)),
                List.of(new SalePayment(PaymentMethod.CASH,total,total)));
    }
    private long line(long saleId) throws Exception {
        try(var c=DatabaseManager.getConnection();var q=c.prepareStatement("SELECT id FROM sale_detail WHERE sale_id=?")) {
            q.setLong(1,saleId);try(var r=q.executeQuery()) {assertTrue(r.next());return r.getLong(1);}
        }
    }
    private long count(String table) throws Exception {
        try(var c=DatabaseManager.getConnection();var q=c.createStatement();var r=q.executeQuery("SELECT COUNT(*) FROM "+table)) {r.next();return r.getLong(1);}
    }
    @Test void migrationPreservesExistingCatalogueAndMoneyAndDoesNotInventStock(@TempDir java.nio.file.Path directory) throws Exception {
        String url="jdbc:sqlite:"+directory.resolve("v3.db");
        org.flywaydb.core.Flyway.configure().dataSource(url,null,null).locations("classpath:db/migration").target("3").load().migrate();
        try(var c=DriverManager.getConnection(url);var q=c.createStatement()) {
            q.executeUpdate("INSERT INTO product(category_id,name,sale_unit,unit_price,active) VALUES(1,'Existente','UNIT',1000,1)");
            q.executeUpdate("INSERT INTO sale(ticket_number,sold_at,total_amount,status) VALUES('000001','2026-11-27T12:00:00',2000,'COMPLETED')");
        }
        org.flywaydb.core.Flyway.configure().dataSource(url,null,null).locations("classpath:db/migration").load().migrate();
        try(var c=DriverManager.getConnection(url);var q=c.createStatement();var r=q.executeQuery("SELECT p.stock_amount,p.name,s.total_amount FROM product p CROSS JOIN sale s")) {
            assertTrue(r.next());assertNull(r.getObject(1));assertEquals("Existente",r.getString(2));assertEquals(2000,r.getLong(3));
        }
    }
    @Test void unknownAndZeroAreDifferentAndOpeningIsAuditedOnce() {
        var unknown=product(SaleUnit.UNIT,null);var empty=product(SaleUnit.UNIT,0L);
        assertNull(repository.findById(unknown.id()).stockAmount());assertTrue(stock.history(unknown.id()).isEmpty());
        assertEquals(0L,repository.findById(empty.id()).stockAmount());assertEquals(1,stock.history(empty.id()).size());
        assertThrows(RepositoryException.class,()->stock.adjust(unknown.id(),SaleUnit.UNIT,StockOperation.ENTRY,3,"Compra"));
        stock.adjust(unknown.id(),SaleUnit.UNIT,StockOperation.INITIAL,5,"Conteo inicial");
        assertEquals(5L,repository.findById(unknown.id()).stockAmount());
        assertThrows(RepositoryException.class,()->stock.adjust(unknown.id(),SaleUnit.UNIT,StockOperation.INITIAL,8,"Repetir"));
        assertEquals(5L,repository.findById(unknown.id()).stockAmount());
    }
    @Test void entriesLossesPhysicalCountsAndManualReturnsHaveExplicitArithmetic() {
        var p=product(SaleUnit.UNIT,10L);
        stock.adjust(p.id(),SaleUnit.UNIT,StockOperation.ENTRY,5,"Compra sin ticket");
        stock.adjust(p.id(),SaleUnit.UNIT,StockOperation.LOSS,2,"Dañados");
        stock.adjust(p.id(),SaleUnit.UNIT,StockOperation.RETURN,1,"Devolución manual");
        assertEquals(14L,repository.findById(p.id()).stockAmount());
        stock.adjust(p.id(),SaleUnit.UNIT,StockOperation.COUNT,4,"Conteo físico");
        assertEquals(4L,repository.findById(p.id()).stockAmount());assertEquals(-10,stock.history(p.id()).getFirst().delta());
        assertThrows(ValidationException.class,()->stock.adjust(p.id(),SaleUnit.UNIT,StockOperation.ENTRY,0,"Compra"));
        assertThrows(ValidationException.class,()->stock.adjust(p.id(),SaleUnit.UNIT,StockOperation.LOSS,-1,"Pérdida"));
        assertThrows(ValidationException.class,()->stock.adjust(p.id(),SaleUnit.UNIT,StockOperation.ENTRY,1," "));
        assertEquals(4L,repository.findById(p.id()).stockAmount());
    }
    @Test void saleMayOverdrawAndWarningsAggregateRepeatedProductLines() {
        var p=product(SaleUnit.UNIT,2L);
        var details=List.of(new SaleDetail(p.id(),2,null),new SaleDetail(p.id(),1,null));
        assertEquals(1,StockService.shortages(details,List.of(p)).size());
        sales.createSale(details,List.of(new SalePayment(PaymentMethod.CASH,3000,3000L)));
        assertEquals(-1L,repository.findById(p.id()).stockAmount());assertEquals(3,stock.history(p.id()).size());
        var unknown=product(SaleUnit.UNIT,null);sell(unknown,3);
        assertNull(repository.findById(unknown.id()).stockAmount());assertTrue(stock.history(unknown.id()).isEmpty());
    }
    @Test void weightSalesAndOptInRefundsUseWholeGrams() throws Exception {
        var p=product(SaleUnit.WEIGHT,2500L);long sale=sell(p,750);
        assertEquals(1750L,repository.findById(p.id()).stockAmount());
        refunds.createRefund(new Refund(sale,"Apto para vender",PaymentMethod.CASH,null,List.of(new RefundDetail(line(sale),null,250,true))));
        assertEquals(2000L,repository.findById(p.id()).stockAmount());
        refunds.createRefund(new Refund(sale,"Dañado",PaymentMethod.CASH,null,List.of(new RefundDetail(line(sale),null,500))));
        assertEquals(2000L,repository.findById(p.id()).stockAmount());
        assertThrows(RepositoryException.class,()->refunds.createRefund(new Refund(sale,"Duplicada",PaymentMethod.CASH,null,List.of(new RefundDetail(line(sale),null,1,true)))));
        assertEquals(2000L,repository.findById(p.id()).stockAmount());
    }
    @Test void failedPaymentDoesNotChangeStockOrSale() throws Exception {
        var p=product(SaleUnit.UNIT,5L);long before=count("sale");
        assertThrows(RepositoryException.class,()->sales.createSale(List.of(new SaleDetail(p.id(),2,null)),List.of(new SalePayment(PaymentMethod.CASH,1000,1000L))));
        assertEquals(5L,repository.findById(p.id()).stockAmount());assertEquals(1,stock.history(p.id()).size());assertEquals(before,count("sale"));
    }
    private void trigger(Product p,String type,boolean create) throws Exception {
        try(var c=DatabaseManager.getConnection();var q=c.createStatement()) {
            q.execute(create?"CREATE TRIGGER stock_failure BEFORE INSERT ON stock_movement WHEN NEW.product_id="+p.id()+" AND NEW.movement_type='"+type+"' BEGIN SELECT RAISE(ABORT,'forced failure'); END":"DROP TRIGGER stock_failure");
        }
    }
    @Test void movementFailureRollsBackBothSaleAndRefundMoney() throws Exception {
        var p=product(SaleUnit.UNIT,5L);long before=count("sale");trigger(p,"SALE",true);
        try {assertThrows(RepositoryException.class,()->sell(p,2));}finally {trigger(p,"SALE",false);}
        assertEquals(before,count("sale"));assertEquals(5L,repository.findById(p.id()).stockAmount());assertEquals(1,stock.history(p.id()).size());
        long sale=sell(p,2),line=line(sale),returns=count("refund");trigger(p,"REFUND",true);
        try {assertThrows(RepositoryException.class,()->refunds.createRefund(new Refund(sale,"Prueba",PaymentMethod.CASH,null,List.of(new RefundDetail(line,1,null,true)))));}finally {trigger(p,"REFUND",false);}
        assertEquals(returns,count("refund"));assertEquals(3L,repository.findById(p.id()).stockAmount());assertEquals(2,stock.history(p.id()).size());
    }
    @Test void editPreservesBalanceAndCannotReinterpretUnits() {
        var p=product(SaleUnit.UNIT,10L);
        products.updateProduct(new Product(p.id(),p.categoryId(),p.name()+" editado",SaleUnit.UNIT,BigDecimal.valueOf(2000),null,true));
        assertEquals(10L,repository.findById(p.id()).stockAmount());
        assertThrows(ValidationException.class,()->products.updateProduct(new Product(p.id(),p.categoryId(),p.name(),SaleUnit.WEIGHT,null,BigDecimal.valueOf(2000),true)));
        assertThrows(RepositoryException.class,()->stock.adjust(p.id(),SaleUnit.WEIGHT,StockOperation.ENTRY,2000,"Unidad incorrecta"));
    }
    @Test void overflowAndInvalidOpeningAreRejectedWithoutLosingStock() {
        var p=product(SaleUnit.UNIT,Long.MAX_VALUE);
        assertThrows(RepositoryException.class,()->stock.adjust(p.id(),SaleUnit.UNIT,StockOperation.ENTRY,1,"Exceso"));
        assertEquals(Long.MAX_VALUE,repository.findById(p.id()).stockAmount());assertEquals(1,stock.history(p.id()).size());
        assertThrows(ValidationException.class,()->product(SaleUnit.UNIT,-1L));
        assertThrows(ValidationException.class,()->StockService.initialAmount("1.5"));
        assertNull(StockService.initialAmount(""));assertEquals(0L,StockService.initialAmount("0"));
    }

    @Test void staleCountCannotOverwriteNewMovementsButEntryUsesCurrentBalance() {
        var p=product(SaleUnit.UNIT,10L);
        stock.adjust(p,StockOperation.ENTRY,5,"Primera compra");
        assertThrows(RepositoryException.class,()->stock.adjust(p,StockOperation.COUNT,8,"Conteo viejo"));
        assertEquals(15L,repository.findById(p.id()).stockAmount());
        stock.adjust(p,StockOperation.ENTRY,2,"Otra compra");
        assertEquals(17L,repository.findById(p.id()).stockAmount());
    }
    @Test void openingMovementFailureRollsBackProductCreation() throws Exception {
        long before=count("product");
        try(var c=DatabaseManager.getConnection();var q=c.createStatement()) {
            q.execute("CREATE TRIGGER opening_failure BEFORE INSERT ON stock_movement WHEN NEW.movement_type='INITIAL' BEGIN SELECT RAISE(ABORT,'forced opening failure'); END");
        }
        try {assertThrows(RepositoryException.class,()->product(SaleUnit.UNIT,10L));}
        finally {try(var c=DatabaseManager.getConnection();var q=c.createStatement()) {q.execute("DROP TRIGGER opening_failure");}}
        assertEquals(before,count("product"));
    }
    @Test void refundOfUncountedProductStaysUnknownAndRecordsRestockChoice() throws Exception {
        var p=product(SaleUnit.UNIT,null);long sale=sell(p,1);
        refunds.createRefund(new Refund(sale,"Apto",PaymentMethod.CASH,null,List.of(new RefundDetail(line(sale),1,null,true))));
        assertNull(repository.findById(p.id()).stockAmount());assertTrue(stock.history(p.id()).isEmpty());
        var history=new pos.service.SaleHistoryService(new SaleHistoryRepository()).findSaleHistory(sale);
        assertTrue(history.refunds().getFirst().details().getFirst().restock());
    }

}
