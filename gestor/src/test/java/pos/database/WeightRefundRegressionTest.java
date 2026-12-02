package pos.database;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import pos.model.*;
import pos.repository.*;
import pos.service.*;

class WeightRefundRegressionTest {
    @Test
    void repeatedRoundedRefundsNeverExceedOriginalLineAmount() throws Exception {
        DatabaseManager.initialize();
        Category category = new CategoryService(new CategoryRepository())
                .createCategory("Rounding " + System.nanoTime(), "fas-tag", "#446688");
        Product product = new ProductRepository().create(new Product(0, category.id(),
                "Weight rounding", SaleUnit.WEIGHT, null, BigDecimal.valueOf(500), true));
        long saleId = new SaleService(new SaleRepository()).createSale(
                List.of(new SaleDetail(product.id(), null, 4)),
                List.of(new SalePayment(PaymentMethod.CASH, 2, 2L)));
        long lineId;
        try (var connection = DatabaseManager.getConnection();
                var statement = connection.prepareStatement("SELECT id FROM sale_detail WHERE sale_id = ?")) {
            statement.setLong(1, saleId);
            try (var result = statement.executeQuery()) {
                assertTrue(result.next());
                lineId = result.getLong(1);
            }
        }
        RefundService refunds = new RefundService(new RefundRepository());
        long refunded = 0;
        for (int index = 0; index < 4; index++) {
            var details = List.of(new RefundDetail(lineId, null, 1));
            long estimate = refunds.estimateRefundTotal(saleId, details);
            assertTrue(estimate >= 0);
            assertTrue(estimate <= 2 - refunded, "Refund must not exceed the remaining amount");
            refunds.createRefund(new Refund(saleId, "Partial weight return",
                    PaymentMethod.CASH, null, details));
            refunded += estimate;
        }
        assertEquals(2, refunded);
        assertThrows(RepositoryException.class, () -> refunds.estimateRefundTotal(
                saleId, List.of(new RefundDetail(lineId, null, 1))));
        try (var connection = DatabaseManager.getConnection();
                var statement = connection.prepareStatement(
                        "SELECT SUM(total_amount) FROM refund WHERE sale_id = ?")) {
            statement.setLong(1, saleId);
            try (var result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals(2, result.getLong(1));
            }
        }
    }
}
