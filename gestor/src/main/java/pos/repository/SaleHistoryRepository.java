package pos.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import pos.database.DatabaseManager;
import pos.model.PaymentMethod;
import pos.model.RefundDetailHistory;
import pos.model.RefundHistory;
import pos.model.SaleHistory;
import pos.model.SaleLineHistory;
import pos.model.SalePaymentHistory;
import pos.model.SaleSummary;
import pos.model.SaleUnit;

public class SaleHistoryRepository {

    public List<SaleSummary> findSales(
            LocalDate fromDate,
            LocalDate toDate,
            String ticketNumber) {
        StringBuilder sql = new StringBuilder("""
                SELECT s.id, s.ticket_number, s.sold_at, s.total_amount,
                       COALESCE((
                           SELECT SUM(r.total_amount)
                           FROM refund r
                           WHERE r.sale_id = s.id
                       ), 0) AS refunded_amount
                FROM sale s
                WHERE 1 = 1
                """);
        List<Object> parameters = new ArrayList<>();

        if (fromDate != null) {
            sql.append(" AND s.sold_at >= ?");
            parameters.add(fromDate.atStartOfDay().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        }
        if (toDate != null) {
            sql.append(" AND s.sold_at < ?");
            parameters.add(toDate.plusDays(1).atStartOfDay()
                    .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        }
        if (ticketNumber != null && !ticketNumber.isBlank()) {
            sql.append(" AND s.ticket_number = ?");
            parameters.add(ticketNumber.trim());
        }
        sql.append(" ORDER BY s.sold_at DESC, s.id DESC");

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int index = 0; index < parameters.size(); index++) {
                statement.setObject(index + 1, parameters.get(index));
            }

            List<SaleSummary> sales = new ArrayList<>();
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    sales.add(mapSaleSummary(result));
                }
            }
            return sales;
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo consultar el historial de ventas", exception);
        }
    }

    public SaleHistory findSaleHistory(long saleId) {
        try (Connection connection = DatabaseManager.getConnection()) {
            SaleSummary summary = findSaleSummary(connection, saleId);
            if (summary == null) {
                throw new RepositoryException("No se encontró la venta seleccionada");
            }

            return new SaleHistory(
                    summary,
                    findSaleLines(connection, saleId),
                    findSalePayments(connection, saleId),
                    findRefunds(connection, saleId));
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo consultar el detalle de la venta", exception);
        }
    }

    private SaleSummary findSaleSummary(Connection connection, long saleId) throws SQLException {
        String sql = """
                SELECT s.id, s.ticket_number, s.sold_at, s.total_amount,
                       COALESCE((
                           SELECT SUM(r.total_amount)
                           FROM refund r
                           WHERE r.sale_id = s.id
                       ), 0) AS refunded_amount
                FROM sale s
                WHERE s.id = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saleId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapSaleSummary(result) : null;
            }
        }
    }

    private SaleSummary mapSaleSummary(ResultSet result) throws SQLException {
        long totalAmount = result.getLong("total_amount");
        long refundedAmount = result.getLong("refunded_amount");
        return new SaleSummary(
                result.getLong("id"),
                result.getString("ticket_number"),
                LocalDateTime.parse(
                        result.getString("sold_at"),
                        DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                totalAmount,
                refundedAmount,
                totalAmount - refundedAmount);
    }

    private List<SaleLineHistory> findSaleLines(
            Connection connection,
            long saleId) throws SQLException {
        String sql = """
                SELECT sd.id, sd.product_name, sd.category_name, sd.sale_unit,
                       sd.quantity, sd.grams, sd.applied_unit_price,
                       sd.applied_price_per_kg, sd.line_total,
                       COALESCE(rd.returned_quantity, 0) AS returned_quantity,
                       COALESCE(rd.returned_grams, 0) AS returned_grams,
                       COALESCE(rd.refunded_amount, 0) AS refunded_amount
                FROM sale_detail sd
                LEFT JOIN (
                    SELECT rd.sale_detail_id,
                           SUM(COALESCE(rd.quantity, 0)) AS returned_quantity,
                           SUM(COALESCE(rd.grams, 0)) AS returned_grams,
                           SUM(rd.refund_amount) AS refunded_amount
                    FROM refund_detail rd
                    JOIN refund r ON r.id = rd.refund_id
                    WHERE r.sale_id = ?
                    GROUP BY rd.sale_detail_id
                ) rd ON rd.sale_detail_id = sd.id
                WHERE sd.sale_id = ?
                ORDER BY sd.id
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saleId);
            statement.setLong(2, saleId);
            try (ResultSet result = statement.executeQuery()) {
                List<SaleLineHistory> lines = new ArrayList<>();
                while (result.next()) {
                    lines.add(new SaleLineHistory(
                            result.getLong("id"),
                            result.getString("product_name"),
                            result.getString("category_name"),
                            SaleUnit.valueOf(result.getString("sale_unit")),
                            nullableInteger(result, "quantity"),
                            nullableInteger(result, "grams"),
                            nullableLong(result, "applied_unit_price"),
                            nullableLong(result, "applied_price_per_kg"),
                            result.getLong("line_total"),
                            result.getInt("returned_quantity"),
                            result.getInt("returned_grams"),
                            result.getLong("refunded_amount")));
                }
                return lines;
            }
        }
    }

    private List<SalePaymentHistory> findSalePayments(
            Connection connection,
            long saleId) throws SQLException {
        String sql = """
                SELECT method, applied_amount, tendered_amount, change_amount
                FROM sale_payment
                WHERE sale_id = ?
                ORDER BY id
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saleId);
            try (ResultSet result = statement.executeQuery()) {
                List<SalePaymentHistory> payments = new ArrayList<>();
                while (result.next()) {
                    payments.add(new SalePaymentHistory(
                            PaymentMethod.valueOf(result.getString("method")),
                            result.getLong("applied_amount"),
                            nullableLong(result, "tendered_amount"),
                            nullableLong(result, "change_amount")));
                }
                return payments;
            }
        }
    }

    private List<RefundHistory> findRefunds(
            Connection connection,
            long saleId) throws SQLException {
        String sql = """
                SELECT r.id, r.refunded_at, r.reason, r.total_amount,
                       rp.method, rp.transfer_reference
                FROM refund r
                JOIN refund_payment rp ON rp.refund_id = r.id
                WHERE r.sale_id = ?
                ORDER BY r.refunded_at DESC, r.id DESC
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saleId);
            try (ResultSet result = statement.executeQuery()) {
                List<RefundHistory> refunds = new ArrayList<>();
                while (result.next()) {
                    long refundId = result.getLong("id");
                    refunds.add(new RefundHistory(
                            refundId,
                            LocalDateTime.parse(
                                    result.getString("refunded_at"),
                                    DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                            result.getString("reason"),
                            result.getLong("total_amount"),
                            PaymentMethod.valueOf(result.getString("method")),
                            result.getString("transfer_reference"),
                            findRefundDetails(connection, refundId)));
                }
                return refunds;
            }
        }
    }

    private List<RefundDetailHistory> findRefundDetails(
            Connection connection,
            long refundId) throws SQLException {
        String sql = """
                SELECT sd.product_name, rd.quantity, rd.grams, rd.refund_amount, rd.restock
                FROM refund_detail rd
                JOIN sale_detail sd ON sd.id = rd.sale_detail_id
                WHERE rd.refund_id = ?
                ORDER BY rd.id
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, refundId);
            try (ResultSet result = statement.executeQuery()) {
                List<RefundDetailHistory> details = new ArrayList<>();
                while (result.next()) {
                    details.add(new RefundDetailHistory(
                            result.getString("product_name"),
                            nullableInteger(result, "quantity"),
                            nullableInteger(result, "grams"),
                            result.getLong("refund_amount"), result.getInt("restock")==1));
                }
                return details;
            }
        }
    }

    private Integer nullableInteger(ResultSet result, String column) throws SQLException {
        int value = result.getInt(column);
        return result.wasNull() ? null : value;
    }

    private Long nullableLong(ResultSet result, String column) throws SQLException {
        long value = result.getLong(column);
        return result.wasNull() ? null : value;
    }
}
