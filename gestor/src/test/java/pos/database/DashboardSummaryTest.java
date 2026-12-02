package pos.database;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import pos.model.*;
import pos.repository.*;
import pos.service.*;
class DashboardSummaryTest {
 @Test void summaryReflectsSalesReturnsAndActiveProducts() throws Exception {
  DatabaseManager.initialize();
  var dashboard = new DashboardRepository();
  var day = LocalDate.now();
  var before = dashboard.load(day);
  var category = new CategoryService(new CategoryRepository()).createCategory("Dashboard " + System.nanoTime(), "fas-tag", "#446688");
  var products = new ProductRepository();
  var product = products.create(new Product(0,category.id(),"Dashboard product",SaleUnit.UNIT,BigDecimal.valueOf(1000),null,true));
  long saleId = new SaleService(new SaleRepository()).createSale(List.of(new SaleDetail(product.id(),2,null)),List.of(new SalePayment(PaymentMethod.CASH,2000,2000L)));
  var after = dashboard.load(day);
  assertEquals(before.salesToday()+1,after.salesToday());
  assertEquals(before.revenueToday()+2000,after.revenueToday());
  assertEquals(before.activeProducts()+1,after.activeProducts());
  long line;
  try(var connection=DatabaseManager.getConnection(); var statement=connection.prepareStatement("SELECT id FROM sale_detail WHERE sale_id = ?")) {
   statement.setLong(1,saleId);
   try(var result=statement.executeQuery()) { assertTrue(result.next()); line=result.getLong(1); }
  }
  new RefundService(new RefundRepository()).createRefund(new Refund(saleId,"Summary test",PaymentMethod.CASH,null,List.of(new RefundDetail(line,1,null))));
  assertEquals(before.refundsToday()+1,dashboard.load(day).refundsToday());
  // The card is explicitly labelled gross sales; refunds do not change that figure.
  assertEquals(after.revenueToday(),dashboard.load(day).revenueToday());
  new ProductService(products,new CategoryRepository()).setProductActive(product.id(),false);
  assertEquals(before.activeProducts(),dashboard.load(day).activeProducts());
 }
}
