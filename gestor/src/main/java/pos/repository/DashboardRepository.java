package pos.repository;
import java.time.LocalDate;
import pos.database.DatabaseManager;
import pos.model.DashboardSummary;
public class DashboardRepository {
    public DashboardSummary load(LocalDate day) {
        String sql = """
            SELECT (SELECT COUNT(*) FROM sale WHERE sold_at >= ? AND sold_at < ?) AS sales,
                   (SELECT COALESCE(SUM(total_amount), 0) FROM sale WHERE sold_at >= ? AND sold_at < ?) AS revenue,
                   (SELECT COUNT(*) FROM product WHERE active = 1) AS products,
                   (SELECT COUNT(*) FROM refund WHERE refunded_at >= ? AND refunded_at < ?) AS refunds
            """;
        try (var connection = DatabaseManager.getConnection(); var statement = connection.prepareStatement(sql)) {
            String from = day.atStartOfDay().toString();
            String until = day.plusDays(1).atStartOfDay().toString();
            for (int i = 1; i <= 6; i += 2) { statement.setString(i, from); statement.setString(i + 1, until); }
            try (var result = statement.executeQuery()) {
                result.next();
                return new DashboardSummary(result.getLong("sales"), result.getLong("revenue"),
                        result.getLong("products"), result.getLong("refunds"));
            }
        } catch (java.sql.SQLException exception) { throw new RepositoryException("No se pudo cargar el resumen", exception); }
    }
}
