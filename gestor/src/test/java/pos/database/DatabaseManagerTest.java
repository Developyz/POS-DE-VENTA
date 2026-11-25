package pos.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pos.model.Category;
import pos.model.PaymentMethod;
import pos.model.Product;
import pos.model.Refund;
import pos.model.RefundDetail;
import pos.model.SaleHistory;
import pos.model.SaleDetail;
import pos.model.SalePayment;
import pos.model.TicketData;
import pos.model.SaleUnit;
import pos.repository.AppConfigRepository;
import pos.repository.CategoryRepository;
import pos.repository.ProductRepository;
import pos.repository.PrintAttemptRepository;
import pos.repository.RefundRepository;
import pos.repository.RepositoryException;
import pos.repository.SaleHistoryRepository;
import pos.repository.SaleRepository;
import pos.service.AppConfigService;
import pos.service.CategoryService;
import pos.service.ProductService;
import pos.service.PrintService;
import pos.service.RefundService;
import pos.service.SaleService;
import pos.service.SaleHistoryService;
import pos.service.TicketService;
import pos.service.ValidationException;

class DatabaseManagerTest {

    @BeforeAll
    static void initializeDatabase() {
        DatabaseManager.initialize();
    }

    @Test
    void createsDatabaseAndDefaultCategories() throws Exception {
        try (Connection connection = DatabaseManager.getConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        "SELECT COUNT(*) AS category_count FROM category")) {
            assertNotNull(DatabaseManager.databasePath());
            assertNotNull(DatabaseManager.getJdbcUrl());
            assertTrue(result.next());
            assertTrue(result.getInt("category_count") >= 3);
        }
    }

    @Test
    void createsCompleteDomainSchema() throws Exception {
        Set<String> expectedTables = Set.of(
                "category",
                "product",
                "sale",
                "sale_detail",
                "sale_payment",
                "refund",
                "refund_detail",
                "refund_payment",
                "app_config",
                "print_attempt");

        try (Connection connection = DatabaseManager.getConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        "SELECT name FROM sqlite_master "
                                + "WHERE type = 'table' AND name NOT LIKE 'sqlite_%' "
                                + "AND name NOT LIKE 'flyway_%'")) {
            Set<String> tables = new HashSet<>();
            while (result.next()) {
                tables.add(result.getString("name"));
            }
            assertTrue(tables.containsAll(expectedTables));
        }
    }

    @Test
    void enablesForeignKeysAndCreatesSingletonConfiguration() throws Exception {
        try (Connection connection = DatabaseManager.getConnection();
                Statement foreignKeyStatement = connection.createStatement();
                ResultSet foreignKeys = foreignKeyStatement.executeQuery("PRAGMA foreign_keys")) {
            assertTrue(foreignKeys.next());
            assertEquals(1, foreignKeys.getInt(1));
        }

        try (Connection connection = DatabaseManager.getConnection();
                Statement configStatement = connection.createStatement();
                ResultSet config = configStatement.executeQuery(
                        "SELECT store_name, paper_width_mm, theme FROM app_config WHERE id = 1")) {
            assertTrue(config.next());
            assertEquals("demo", config.getString("store_name"));
            assertEquals(58, config.getInt("paper_width_mm"));
            assertEquals("LIGHT", config.getString("theme"));
        }
    }

    @Test
    void saleServiceCreatesACompleteSaleTransaction() throws Exception {
        Category category = new pos.service.CategoryService(new CategoryRepository())
                .createCategory(
                        "Prueba " + System.nanoTime(),
                        "fas-tag",
                        "#32A9D2");
        Product product = new ProductRepository().create(new Product(
                0,
                category.id(),
                "Producto prueba " + System.nanoTime(),
                SaleUnit.UNIT,
                BigDecimal.valueOf(500),
                null,
                true));

        long saleId = 0;
        try (Connection connection = DatabaseManager.getConnection()) {
            SaleService service = new SaleService(new SaleRepository());
            saleId = service.createSale(
                    List.of(new SaleDetail(product.id(), 2, null)),
                    List.of(
                            new SalePayment(PaymentMethod.CASH, 700, 800L),
                            new SalePayment(PaymentMethod.TRANSFER, 300, null)));

            assertTrue(saleId > 0);
            try (var statement = connection.createStatement();
                    ResultSet paymentResult = statement.executeQuery(
                            "SELECT SUM(applied_amount) AS applied, MAX(change_amount) AS cash_change "
                                    + "FROM sale_payment WHERE sale_id = " + saleId)) {
                assertTrue(paymentResult.next());
                assertEquals(1000, paymentResult.getLong("applied"));
                assertEquals(100, paymentResult.getLong("cash_change"));
            }
        } finally {
            long finalSaleId = saleId;
            try (Connection connection = DatabaseManager.getConnection();
                    Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM sale_detail WHERE sale_id = " + finalSaleId);
                statement.executeUpdate("DELETE FROM sale_payment WHERE sale_id = " + finalSaleId);
                statement.executeUpdate("DELETE FROM sale WHERE id = " + finalSaleId);
                statement.executeUpdate("DELETE FROM product WHERE id = " + product.id());
                statement.executeUpdate("DELETE FROM category WHERE id = " + category.id());
            } catch (Exception exception) {
                throw new RuntimeException("No se pudo limpiar la venta de prueba", exception);
            }
        }
    }

    @Test
    void saleServiceRejectsEmptyLines() {
        SaleService service = new SaleService(new SaleRepository());
        org.junit.jupiter.api.Assertions.assertThrows(
                ValidationException.class,
                () -> service.createSale(
                        List.of(),
                        List.of(new SalePayment(PaymentMethod.CASH, 1000, 1000L))));
    }

    @Test
    void saleServiceAllowsAtMostTwoDistinctPaymentMethods() {
        SaleService service = new SaleService(new SaleRepository());
        List<SaleDetail> details = List.of(new SaleDetail(1, 1, null));

        assertThrows(
                ValidationException.class,
                () -> service.createSale(
                        details,
                        List.of(
                                new SalePayment(PaymentMethod.CASH, 1, 1L),
                                new SalePayment(PaymentMethod.CARD, 1, null),
                                new SalePayment(PaymentMethod.TRANSFER, 1, null))));
        assertThrows(
                ValidationException.class,
                () -> service.createSale(
                        details,
                        List.of(
                                new SalePayment(PaymentMethod.CASH, 1, 1L),
                                new SalePayment(PaymentMethod.CASH, 1, 1L))));
    }

    @Test
    void saleRepositoryRejectsAmountsThatOverflowLong() throws Exception {
        Category category = new CategoryService(new CategoryRepository()).createCategory(
                "Overflow " + System.nanoTime(),
                "fas-tag",
                "#446688");
        ProductRepository products = new ProductRepository();
        Product maximumUnitPrice = products.create(new Product(
                0,
                category.id(),
                "Precio máximo " + System.nanoTime(),
                SaleUnit.UNIT,
                BigDecimal.valueOf(Long.MAX_VALUE),
                null,
                true));
        Product maximumWeightPrice = products.create(new Product(
                0,
                category.id(),
                "Peso máximo " + System.nanoTime(),
                SaleUnit.WEIGHT,
                null,
                BigDecimal.valueOf(Long.MAX_VALUE),
                true));
        Product lowPrice = products.create(new Product(
                0,
                category.id(),
                "Precio bajo " + System.nanoTime(),
                SaleUnit.UNIT,
                BigDecimal.ONE,
                null,
                true));

        try {
            SaleRepository repository = new SaleRepository();
            List<SalePayment> validPayment = List.of(
                    new SalePayment(PaymentMethod.CASH, 1, 1L));

            assertSaleAmountOverflow(
                    repository,
                    List.of(new SaleDetail(maximumUnitPrice.id(), 2, null)),
                    validPayment);
            assertSaleAmountOverflow(
                    repository,
                    List.of(
                            new SaleDetail(maximumUnitPrice.id(), 1, null),
                            new SaleDetail(maximumUnitPrice.id(), 1, null)),
                    validPayment);
            assertSaleAmountOverflow(
                    repository,
                    List.of(new SaleDetail(maximumWeightPrice.id(), null, 2000)),
                    validPayment);
            assertSaleAmountOverflow(
                    repository,
                    List.of(new SaleDetail(lowPrice.id(), 1, null)),
                    List.of(
                            new SalePayment(PaymentMethod.CASH, Long.MAX_VALUE, Long.MAX_VALUE),
                            new SalePayment(PaymentMethod.TRANSFER, 1, null)));
        } finally {
            try (Connection connection = DatabaseManager.getConnection();
                    var statement = connection.prepareStatement(
                            "DELETE FROM product WHERE category_id = ?")) {
                statement.setLong(1, category.id());
                statement.executeUpdate();
            }
            try (Connection connection = DatabaseManager.getConnection();
                    var statement = connection.prepareStatement(
                            "DELETE FROM category WHERE id = ?")) {
                statement.setLong(1, category.id());
                statement.executeUpdate();
            }
        }
    }

    @Test
    void weightSaleRoundsHalfUpToTheNearestGuarani() throws Exception {
        CategoryService categories = new CategoryService(new CategoryRepository());
        Category category = categories.createCategory(
                "Peso " + System.nanoTime(),
                "fas-tag",
                "#446688");
        Product product = new ProductRepository().create(new Product(
                0,
                category.id(),
                "Peso prueba " + System.nanoTime(),
                SaleUnit.WEIGHT,
                null,
                BigDecimal.valueOf(500),
                true));

        long saleId = 0;
        try {
            SaleService service = new SaleService(new SaleRepository());
            saleId = service.createSale(
                    List.of(new SaleDetail(product.id(), null, 1001)),
                    List.of(new SalePayment(PaymentMethod.CASH, 501, 501L)));

            try (Connection connection = DatabaseManager.getConnection();
                    var statement = connection.prepareStatement(
                            "SELECT s.total_amount, sd.line_total, sd.grams "
                                    + "FROM sale s JOIN sale_detail sd ON sd.sale_id = s.id "
                                    + "WHERE s.id = ?")) {
                statement.setLong(1, saleId);
                try (ResultSet result = statement.executeQuery()) {
                    assertTrue(result.next());
                    assertEquals(501, result.getLong("total_amount"));
                    assertEquals(501, result.getLong("line_total"));
                    assertEquals(1001, result.getInt("grams"));
                }
            }
        } finally {
            try (Connection connection = DatabaseManager.getConnection();
                    Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM sale_detail WHERE sale_id = " + saleId);
                statement.executeUpdate("DELETE FROM sale_payment WHERE sale_id = " + saleId);
                statement.executeUpdate("DELETE FROM sale WHERE id = " + saleId);
                statement.executeUpdate("DELETE FROM product WHERE id = " + product.id());
            }
            categories.deleteCategory(category.id());
        }
    }

    @Test
    void refundHistoryTracksPartialWeightReturnsAndFinalRoundingBalance() throws Exception {
        CategoryService categories = new CategoryService(new CategoryRepository());
        Category category = categories.createCategory(
                "Devolución " + System.nanoTime(),
                "fas-tag",
                "#446688");
        Product product = new ProductRepository().create(new Product(
                0,
                category.id(),
                "Peso devolución " + System.nanoTime(),
                SaleUnit.WEIGHT,
                null,
                BigDecimal.valueOf(500),
                true));

        long saleId = 0;
        try {
            SaleService saleService = new SaleService(new SaleRepository());
            saleId = saleService.createSale(
                    List.of(new SaleDetail(product.id(), null, 1001)),
                    List.of(new SalePayment(PaymentMethod.CASH, 501, 501L)));
            long saleDetailId;
            try (Connection connection = DatabaseManager.getConnection();
                    var statement = connection.prepareStatement(
                            "SELECT id FROM sale_detail WHERE sale_id = ?")) {
                statement.setLong(1, saleId);
                try (ResultSet result = statement.executeQuery()) {
                    assertTrue(result.next());
                    saleDetailId = result.getLong("id");
                }
            }

            RefundService refunds = new RefundService(new RefundRepository());
            RefundDetail firstPart = new RefundDetail(saleDetailId, null, 1000);
            assertEquals(500, refunds.estimateRefundTotal(saleId, List.of(firstPart)));
            long currentSaleId = saleId;
            refunds.createRefund(new Refund(
                    saleId,
                    "Producto parcialmente devuelto",
                    PaymentMethod.TRANSFER,
                    "TRX-100",
                    List.of(firstPart)));
            assertThrows(
                    RepositoryException.class,
                    () -> refunds.estimateRefundTotal(
                            currentSaleId,
                            List.of(new RefundDetail(saleDetailId, null, 2))));

            RefundDetail remainingGram = new RefundDetail(saleDetailId, null, 1);
            assertEquals(1, refunds.estimateRefundTotal(saleId, List.of(remainingGram)));
            refunds.createRefund(new Refund(
                    saleId,
                    "Resto del producto",
                    PaymentMethod.CASH,
                    null,
                    List.of(remainingGram)));

            SaleHistory history = new SaleHistoryService(new SaleHistoryRepository())
                    .findSaleHistory(saleId);
            assertEquals(501, history.summary().totalAmount());
            assertEquals(501, history.summary().refundedAmount());
            assertEquals(0, history.summary().netAmount());
            assertEquals(1001, history.lines().get(0).returnedGrams());
            assertEquals(501, history.lines().get(0).refundedAmount());
            assertEquals(2, history.refunds().size());
            assertTrue(history.refunds().stream()
                    .anyMatch(refund -> "TRX-100".equals(refund.transferReference())));
            assertEquals(1, new SaleHistoryService(new SaleHistoryRepository())
                    .findSales(LocalDate.now(), LocalDate.now(),
                            saleService.findTicketNumber(saleId)).size());
        } finally {
            try (Connection connection = DatabaseManager.getConnection();
                    Statement statement = connection.createStatement()) {
                statement.executeUpdate(
                        "DELETE FROM refund_detail WHERE refund_id IN "
                                + "(SELECT id FROM refund WHERE sale_id = " + saleId + ")");
                statement.executeUpdate(
                        "DELETE FROM refund_payment WHERE refund_id IN "
                                + "(SELECT id FROM refund WHERE sale_id = " + saleId + ")");
                statement.executeUpdate("DELETE FROM refund WHERE sale_id = " + saleId);
                statement.executeUpdate("DELETE FROM sale_detail WHERE sale_id = " + saleId);
                statement.executeUpdate("DELETE FROM sale_payment WHERE sale_id = " + saleId);
                statement.executeUpdate("DELETE FROM sale WHERE id = " + saleId);
                statement.executeUpdate("DELETE FROM product WHERE id = " + product.id());
            }
            categories.deleteCategory(category.id());
        }
    }

    @Test
    void refundServiceRejectsRepeatedSaleLines() {
        RefundService service = new RefundService(new RefundRepository());
        Refund refund = new Refund(
                1,
                "Motivo",
                PaymentMethod.CASH,
                null,
                List.of(
                        new RefundDetail(2, 1, null),
                        new RefundDetail(2, 1, null)));

        assertThrows(ValidationException.class, () -> service.createRefund(refund));
    }

    @Test
    void ticketServiceLoadsSaleSnapshotsAndPersistsFailedPrintAttempts() throws Exception {
        CategoryService categories = new CategoryService(new CategoryRepository());
        Category category = categories.createCategory(
                "Ticket " + System.nanoTime(),
                "fas-tag",
                "#446688");
        Product product = new ProductRepository().create(new Product(
                0,
                category.id(),
                "Producto ticket " + System.nanoTime(),
                SaleUnit.UNIT,
                BigDecimal.valueOf(750),
                null,
                true));

        long saleId = 0;
        try {
            saleId = new SaleService(new SaleRepository()).createSale(
                    List.of(new SaleDetail(product.id(), 2, null)),
                    List.of(new SalePayment(PaymentMethod.CASH, 1500, 2000L)));
            AppConfigService configService = new AppConfigService(new AppConfigRepository());
            TicketData ticket = new TicketService(
                    configService,
                    new SaleHistoryService(new SaleHistoryRepository()))
                    .loadTicket(saleId);

            assertEquals(1500, ticket.saleHistory().summary().totalAmount());
            assertEquals(product.name(), ticket.saleHistory().lines().get(0).productName());
            assertEquals("demo", ticket.config().storeName());

            String printerName = "Impresora de prueba";
            new PrintService(new PrintAttemptRepository()).recordAttempt(
                    saleId,
                    ticket.config(),
                    printerName,
                    false,
                    "Sin papel");
            try (Connection connection = DatabaseManager.getConnection();
                    var statement = connection.prepareStatement(
                            "SELECT printer_name, paper_width_mm, status, error_message "
                                    + "FROM print_attempt WHERE sale_id = ?")) {
                statement.setLong(1, saleId);
                try (ResultSet result = statement.executeQuery()) {
                    assertTrue(result.next());
                    assertEquals(printerName, result.getString("printer_name"));
                    assertEquals(58, result.getInt("paper_width_mm"));
                    assertEquals("FAILED", result.getString("status"));
                    assertEquals("Sin papel", result.getString("error_message"));
                }
            }
        } finally {
            try (Connection connection = DatabaseManager.getConnection();
                    Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM print_attempt WHERE sale_id = " + saleId);
                statement.executeUpdate("DELETE FROM sale_detail WHERE sale_id = " + saleId);
                statement.executeUpdate("DELETE FROM sale_payment WHERE sale_id = " + saleId);
                statement.executeUpdate("DELETE FROM sale WHERE id = " + saleId);
                statement.executeUpdate("DELETE FROM product WHERE id = " + product.id());
            }
            categories.deleteCategory(category.id());
        }
    }

    @Test
    void categoryServiceValidatesAndPersistsCrudFields() throws Exception {
        CategoryService service = new CategoryService(new CategoryRepository());
        String categoryName = "CRUD " + System.nanoTime();
        Category category = service.createCategory(
                categoryName,
                "fas-cake-candles",
                "#AABBCC");

        try {
            assertEquals(categoryName, category.name());
            assertEquals("fas-cake-candles", category.iconKey());
            assertEquals("#AABBCC", category.colorHex());

            service.updateCategory(
                    category.id(),
                    categoryName + " Editada",
                    "fas-burger",
                    "#112233");
            Category updated = new CategoryRepository().findAll().stream()
                    .filter(item -> item.id() == category.id())
                    .findFirst()
                    .orElseThrow();
            assertEquals(categoryName + " Editada", updated.name());
            assertEquals("fas-burger", updated.iconKey());
            assertEquals("#112233", updated.colorHex());

            assertThrows(
                    ValidationException.class,
                    () -> service.createCategory("   ", "fas-tag", "#FFFFFF"));
            assertThrows(
                    ValidationException.class,
                    () -> service.createCategory(
                            "Otra " + System.nanoTime(),
                            "not-an-icon",
                            "#FFFFFF"));
        } finally {
            try (Connection connection = DatabaseManager.getConnection();
                    var statement = connection.prepareStatement(
                            "DELETE FROM category WHERE id = ?")) {
                statement.setLong(1, category.id());
                statement.executeUpdate();
            }
        }
    }

    @Test
    void categoryCanBeDeactivatedAndCannotBeDeletedWhileReferenced() throws Exception {
        CategoryService service = new CategoryService(new CategoryRepository());
        Category category = service.createCategory(
                "Con productos " + System.nanoTime(),
                "fas-tag",
                "#446688");
        Product product = new ProductRepository().create(new Product(
                0,
                category.id(),
                "Producto asociado " + System.nanoTime(),
                SaleUnit.UNIT,
                BigDecimal.valueOf(1000),
                null,
                true));

        try {
            assertThrows(
                    RepositoryException.class,
                    () -> service.deleteCategory(category.id()));
            service.setCategoryActive(category.id(), false);
            assertTrue(service.findActiveCategories().stream()
                    .noneMatch(item -> item.id() == category.id()));
            service.setCategoryActive(category.id(), true);
            assertTrue(service.findActiveCategories().stream()
                    .anyMatch(item -> item.id() == category.id()));
        } finally {
            try (Connection connection = DatabaseManager.getConnection();
                    var statement = connection.prepareStatement(
                            "DELETE FROM product WHERE id = ?")) {
                statement.setLong(1, product.id());
                statement.executeUpdate();
            }
            service.deleteCategory(category.id());
        }
    }

    @Test
    void productServiceCreatesUpdatesAndDeactivatesProducts() throws Exception {
        CategoryService categories = new CategoryService(new CategoryRepository());
        Category category = categories.createCategory(
                "Producto service " + System.nanoTime(),
                "fas-tag",
                "#446688");
        ProductRepository products = new ProductRepository();
        ProductService service = new ProductService(products, new CategoryRepository());
        Product product = service.createProduct(new Product(
                0,
                category.id(),
                "Item service " + System.nanoTime(),
                SaleUnit.WEIGHT,
                null,
                BigDecimal.valueOf(25000),
                true));

        try {
            assertEquals(SaleUnit.WEIGHT, product.saleUnit());
            service.updateProduct(new Product(
                    product.id(),
                    category.id(),
                    product.name() + " actualizado",
                    SaleUnit.UNIT,
                    BigDecimal.valueOf(30000),
                    null,
                    true));
            Product updated = products.findById(product.id());
            assertEquals(SaleUnit.UNIT, updated.saleUnit());
            assertEquals(BigDecimal.valueOf(30000), updated.unitPrice());

            service.setProductActive(product.id(), false);
            assertTrue(service.findProducts("", false).stream()
                    .noneMatch(item -> item.id() == product.id()));
            assertTrue(service.findProducts("", true).stream()
                    .anyMatch(item -> item.id() == product.id() && !item.active()));
        } finally {
            try (Connection connection = DatabaseManager.getConnection();
                    var statement = connection.prepareStatement(
                            "DELETE FROM product WHERE id = ?")) {
                statement.setLong(1, product.id());
                statement.executeUpdate();
            }
            categories.deleteCategory(category.id());
        }
    }

    private void assertSaleAmountOverflow(
            SaleRepository repository,
            List<SaleDetail> details,
            List<SalePayment> payments) {
        RepositoryException exception = assertThrows(
                RepositoryException.class,
                () -> repository.createSale(details, payments));
        assertEquals("El importe de la venta excede el límite permitido", exception.getMessage());
    }
}
