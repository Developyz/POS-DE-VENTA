package pos.repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import pos.database.DatabaseManager;
import pos.model.PaymentMethod;
import pos.model.SaleDetail;
import pos.model.SalePayment;
import pos.model.SaleUnit;

public class SaleRepository {

    public String findTicketNumber(long saleId) {
        String sql = "SELECT ticket_number FROM sale WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saleId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new RepositoryException("No se encontró el ticket de la venta");
                }
                return result.getString("ticket_number");
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo recuperar el número de ticket", exception);
        }
    }

    public long createSale(List<SaleDetail> details, List<SalePayment> payments) {
        return createSaleWithReceipt(details, payments).id();
    }

    public pos.model.SavedSale createSaleWithReceipt(List<SaleDetail> details, List<SalePayment> payments) {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);

            try {
                List<Long> lineTotals = new ArrayList<>(details.size());
                long total = calculateAndValidateDetails(connection, details, lineTotals);
                validatePayments(connection, total, payments);

                String ticketNumber = nextTicketNumber(connection);
                long saleId = insertSale(connection, ticketNumber, total);
                insertDetails(connection, saleId, details, lineTotals);
                insertPayments(connection, saleId, payments);
                for (SaleDetail detail : details) {
                    var state=StockRepository.read(connection,detail.productId());
                    if(state.amount()!=null) {
                        long amount=detail.quantity()!=null?detail.quantity().longValue():detail.grams().longValue();
                        StockRepository.write(connection,detail.productId(),state.unit(),-amount,Math.subtractExact(state.amount(),amount),
                                "SALE","Venta " + ticketNumber,saleId,null);
                    }
                }

                connection.commit();
                return new pos.model.SavedSale(saleId, ticketNumber);
            } catch (ArithmeticException exception) {
                connection.rollback();
                throw new RepositoryException(
                        "El importe de la venta excede el límite permitido",
                        exception);
            } catch (SQLException exception) {
                connection.rollback();
                throw new RepositoryException("No se pudo guardar la venta", exception);
            }
            // This connection is closed here, so do not add an avoidable operation after commit.
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo acceder a la base de datos", exception);
        }
    }

    private long calculateAndValidateDetails(
            Connection connection,
            List<SaleDetail> details,
            List<Long> lineTotals) throws SQLException {
        long total = 0;

        for (SaleDetail detail : details) {
            String sql = """
                    SELECT p.sale_unit, p.unit_price, p.price_per_kg,
                           c.name AS category_name
                    FROM product p
                    JOIN category c ON c.id = p.category_id
                    WHERE p.id = ? AND p.active = 1
                    """;

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, detail.productId());
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        throw new SQLException("Producto activo no encontrado: " + detail.productId());
                    }

                    SaleUnit unit = SaleUnit.valueOf(result.getString("sale_unit"));
                    if (unit == SaleUnit.UNIT) {
                        if (detail.quantity() == null || detail.quantity() <= 0
                                || detail.grams() != null) {
                            throw new SQLException("Cantidad inválida para producto por unidad");
                        }
                        long lineTotal = Math.multiplyExact(
                                result.getLong("unit_price"),
                                detail.quantity().longValue());
                        lineTotals.add(lineTotal);
                        total = Math.addExact(total, lineTotal);
                    } else {
                        if (detail.grams() == null || detail.grams() <= 0
                                || detail.quantity() != null) {
                            throw new SQLException("Peso inválido para producto por peso");
                        }
                        long pricePerKg = result.getLong("price_per_kg");
                        BigDecimal subtotal = BigDecimal.valueOf(pricePerKg)
                                .multiply(BigDecimal.valueOf(detail.grams()))
                                .divide(BigDecimal.valueOf(1000), 0, RoundingMode.HALF_UP);
                        long lineTotal = subtotal.longValueExact();
                        lineTotals.add(lineTotal);
                        total = Math.addExact(total, lineTotal);
                    }
                }
            }
        }
        return total;
    }

    private void validatePayments(
            Connection connection,
            long total,
            List<SalePayment> payments) throws SQLException {
        if (payments.isEmpty()) {
            throw new SQLException("La venta debe tener al menos un medio de pago");
        }

        long appliedTotal = 0;
        for (SalePayment payment : payments) {
            if (payment.appliedAmount() < 0) {
                throw new SQLException("El importe aplicado no puede ser negativo");
            }
            appliedTotal = Math.addExact(appliedTotal, payment.appliedAmount());

            if (payment.method() == PaymentMethod.CASH) {
                if (payment.tenderedAmount() == null
                        || payment.tenderedAmount() < payment.appliedAmount()) {
                    throw new SQLException("El efectivo entregado no cubre el importe aplicado");
                }
            } else if (payment.tenderedAmount() != null) {
                throw new SQLException("El medio no efectivo no admite efectivo entregado");
            }
        }

        if (appliedTotal != total) {
            throw new SQLException("La suma de pagos no coincide con el total");
        }
    }

    private String nextTicketNumber(Connection connection) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(ticket_number AS INTEGER)), 0) + 1 "
                + "FROM sale";
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            return String.format("%06d", result.next() ? result.getLong(1) : 1);
        }
    }

    private long insertSale(
            Connection connection,
            String ticketNumber,
            long total) throws SQLException {
        String sql = "INSERT INTO sale(ticket_number, sold_at, total_amount, status) "
                + "VALUES (?, ?, ?, 'COMPLETED')";

        try (PreparedStatement statement =
                connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, ticketNumber);
            statement.setString(2,
                    LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            statement.setLong(3, total);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se pudo obtener el identificador de la venta");
                }
                return keys.getLong(1);
            }
        }
    }

    private void insertDetails(
            Connection connection,
            long saleId,
            List<SaleDetail> details,
            List<Long> lineTotals) throws SQLException {
        String sql = """
                INSERT INTO sale_detail(
                    sale_id, product_id, product_name, category_name, sale_unit,
                    quantity, grams, applied_unit_price, applied_price_per_kg, line_total
                ) SELECT ?, p.id, p.name, c.name, p.sale_unit,
                         ?, ?, p.unit_price, p.price_per_kg, ?
                  FROM product p
                  JOIN category c ON c.id = p.category_id
                  WHERE p.id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < details.size(); index++) {
                SaleDetail detail = details.get(index);
                statement.setLong(1, saleId);
                statement.setObject(2, detail.quantity());
                statement.setObject(3, detail.grams());
                statement.setLong(4, lineTotals.get(index));
                statement.setLong(5, detail.productId());
                statement.executeUpdate();
            }
        }
    }

    private void insertPayments(
            Connection connection,
            long saleId,
            List<SalePayment> payments) throws SQLException {
        String sql = """
                INSERT INTO sale_payment(
                    sale_id, method, applied_amount, tendered_amount, change_amount
                ) VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (SalePayment payment : payments) {
                Long change = payment.method() == PaymentMethod.CASH
                        ? payment.tenderedAmount() - payment.appliedAmount()
                        : null;
                statement.setLong(1, saleId);
                statement.setString(2, payment.method().name());
                statement.setLong(3, payment.appliedAmount());
                statement.setObject(4, payment.tenderedAmount());
                statement.setObject(5, change);
                statement.executeUpdate();
            }
        }
    }
}
