package pos.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import pos.database.DatabaseManager;

public class PrintAttemptRepository {

    public void create(
            long saleId,
            String printerName,
            int paperWidthMm,
            boolean success,
            String errorMessage) {
        String sql = """
                INSERT INTO print_attempt(
                    sale_id, attempted_at, printer_name, paper_width_mm, status, error_message
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saleId);
            statement.setString(2,
                    pos.database.Timestamps.now());
            statement.setString(3, printerName);
            statement.setInt(4, paperWidthMm);
            statement.setString(5, success ? "SUCCESS" : "FAILED");
            statement.setString(6, success ? null : errorMessage);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo registrar el intento de impresión", exception);
        }
    }
}
