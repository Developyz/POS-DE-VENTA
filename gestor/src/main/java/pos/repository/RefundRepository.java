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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import pos.database.DatabaseManager;
import pos.model.PaymentMethod;
import pos.model.Refund;
import pos.model.RefundDetail;

public class RefundRepository {

    public long estimateRefundTotal(long saleId, List<RefundDetail> details) {
        try (Connection connection = DatabaseManager.getConnection()) {
            return calculateRefundTotal(connection, saleId, details);
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo calcular el importe de la devolución", exception);
        }
    }

    public long createRefund(Refund refund) {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);

            try {
                long refundTotal = calculateRefundTotal(
                        connection,
                        refund.saleId(),
                        refund.details());
                long refundId = insertRefund(connection, refund, refundTotal);

                insertRefundDetails(connection, refundId, refund);
                insertRefundPayment(connection, refundId, refund, refundTotal);
                for (RefundDetail detail : refund.details()) {
                    if (!detail.restock()) continue;
                    try(var query=connection.prepareStatement("SELECT product_id,sale_unit FROM sale_detail WHERE id=? AND sale_id=?")) {
                        query.setLong(1,detail.saleDetailId());query.setLong(2,refund.saleId());
                        try(var row=query.executeQuery()) {
                            if(!row.next()) throw new SQLException("No se encontró el producto devuelto");
                            long productId=row.getLong("product_id");var state=StockRepository.read(connection,productId);
                            if(!state.unit().name().equals(row.getString("sale_unit"))) throw new RepositoryException("Cambió la modalidad del producto. Quita esa línea, agrégala sin reingreso y revisa su stock por separado.");
                            if(state.amount()!=null) {
                                long amount=detail.quantity()!=null?detail.quantity().longValue():detail.grams().longValue();
                                StockRepository.write(connection,productId,state.unit(),amount,Math.addExact(state.amount(),amount),"REFUND",refund.reason(),null,refundId);
                            }
                        }
                    }
                }

                connection.commit();
                return refundId;
            } catch (SQLException exception) {
                connection.rollback();
                throw new RepositoryException("No se pudo guardar la devolución", exception);
            } catch (RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo acceder a la base de datos", exception);
        }
    }

    private long calculateRefundTotal(
            Connection connection,
            long saleId,
            List<RefundDetail> details) throws SQLException {
        Set<Long> saleDetailIds = new HashSet<>();
        long total = 0;
        try {
            for (RefundDetail detail : details) {
                if (!saleDetailIds.add(detail.saleDetailId())) {
                    throw new SQLException("No se puede repetir una línea en la devolución");
                }
                total = Math.addExact(
                        total,
                        calculateLineRefundAmount(connection, saleId, detail));
            }
            return total;
        } catch (ArithmeticException exception) {
            throw new SQLException("El importe de la devolución supera el límite permitido", exception);
        }
    }

    private long calculateLineRefundAmount(
            Connection connection,
            long saleId,
            RefundDetail detail) throws SQLException {
        String sql = """
                SELECT sd.sale_unit, sd.quantity, sd.grams, sd.line_total,
                       sd.applied_unit_price, sd.applied_price_per_kg,
                       COALESCE((
                           SELECT SUM(rd.quantity)
                           FROM refund_detail rd
                           JOIN refund r ON r.id = rd.refund_id
                           WHERE rd.sale_detail_id = sd.id AND r.sale_id = ?
                       ), 0) AS returned_quantity,
                       COALESCE((
                           SELECT SUM(rd.grams)
                           FROM refund_detail rd
                           JOIN refund r ON r.id = rd.refund_id
                           WHERE rd.sale_detail_id = sd.id AND r.sale_id = ?
                       ), 0) AS returned_grams,
                       COALESCE((
                           SELECT SUM(rd.refund_amount)
                           FROM refund_detail rd
                           JOIN refund r ON r.id = rd.refund_id
                           WHERE rd.sale_detail_id = sd.id AND r.sale_id = ?
                       ), 0) AS returned_amount
                FROM sale_detail sd
                WHERE sd.id = ? AND sd.sale_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saleId);
            statement.setLong(2, saleId);
            statement.setLong(3, saleId);
            statement.setLong(4, detail.saleDetailId());
            statement.setLong(5, saleId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Detalle de venta no encontrado");
                }

                String unit = result.getString("sale_unit");
                long lineTotal = result.getLong("line_total");
                long returnedAmount = result.getLong("returned_amount");

                if ("UNIT".equals(unit)) {
                    if (detail.quantity() == null || detail.quantity() <= 0
                            || detail.grams() != null) {
                        throw new SQLException("Cantidad devuelta inválida");
                    }
                    int remaining = result.getInt("quantity") - result.getInt("returned_quantity");
                    if (detail.quantity() > remaining) {
                        throw new SQLException("La devolución supera la cantidad vendida");
                    }
                    if (detail.quantity() == remaining) {
                        return lineTotal - returnedAmount;
                    }
                    return Math.multiplyExact(
                            result.getLong("applied_unit_price"),
                            detail.quantity().longValue());
                }

                if (detail.grams() == null || detail.grams() <= 0
                        || detail.quantity() != null) {
                    throw new SQLException("Peso devuelto inválido");
                }
                int remaining = result.getInt("grams") - result.getInt("returned_grams");
                if (detail.grams() > remaining) {
                    throw new SQLException("La devolución supera el peso vendido");
                }
                if (detail.grams() == remaining) {
                    return lineTotal - returnedAmount;
                }

                long roundedAmount = BigDecimal.valueOf(result.getLong("applied_price_per_kg"))
                        .multiply(BigDecimal.valueOf(detail.grams()))
                        .divide(BigDecimal.valueOf(1000), 0, RoundingMode.HALF_UP)
                        .longValueExact();
                // Repeated HALF_UP rounding must never refund more than was charged.
                return Math.min(roundedAmount, lineTotal - returnedAmount);
            } catch (ArithmeticException exception) {
                throw new SQLException("El importe de la devolución supera el límite permitido", exception);
            }
        }
    }

    private long insertRefund(
            Connection connection,
            Refund refund,
            long total) throws SQLException {
        String sql = "INSERT INTO refund(sale_id, refunded_at, reason, total_amount) "
                + "VALUES (?, ?, ?, ?)";

        try (PreparedStatement statement =
                connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, refund.saleId());
            statement.setString(2,
                    LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            statement.setString(3, refund.reason().trim());
            statement.setLong(4, total);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se pudo obtener la devolución creada");
                }
                return keys.getLong(1);
            }
        }
    }

    private void insertRefundDetails(
            Connection connection,
            long refundId,
            Refund refund) throws SQLException {
        String sql = """
                INSERT INTO refund_detail(
                    refund_id, sale_detail_id, quantity, grams, refund_amount, restock
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (RefundDetail detail : refund.details()) {
                long amount = calculateLineRefundAmount(
                        connection,
                        refund.saleId(),
                        detail);
                statement.setLong(1, refundId);
                statement.setLong(2, detail.saleDetailId());
                statement.setObject(3, detail.quantity());
                statement.setObject(4, detail.grams());
                statement.setLong(5, amount);
                statement.setInt(6, detail.restock() ? 1 : 0);
                statement.executeUpdate();
            }
        }
    }

    private void insertRefundPayment(
            Connection connection,
            long refundId,
            Refund refund,
            long refundTotal) throws SQLException {
        String sql = """
                INSERT INTO refund_payment(
                    refund_id, method, applied_amount, transfer_reference
                ) VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, refundId);
            statement.setString(2, refund.paymentMethod().name());
            statement.setLong(3, refundTotal);
            String reference = refund.transferReference();
            statement.setObject(4,
                    refund.paymentMethod() == PaymentMethod.TRANSFER && reference != null
                            ? reference.trim()
                            : null);
            statement.executeUpdate();
        }
    }
}
