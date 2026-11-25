package pos.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import pos.database.DatabaseManager;
import pos.model.AppConfig;

public class AppConfigRepository {

    public AppConfig get() {
        String sql = """
                SELECT id, store_name, store_address, store_phone, ticket_footer,
                       printer_name, paper_width_mm, theme, updated_at
                FROM app_config
                WHERE id = 1
                """;

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new RepositoryException("La configuración de la tienda no existe");
            }
            return new AppConfig(
                    result.getLong("id"),
                    result.getString("store_name"),
                    result.getString("store_address"),
                    result.getString("store_phone"),
                    result.getString("ticket_footer"),
                    result.getString("printer_name"),
                    result.getInt("paper_width_mm"),
                    result.getString("theme"),
                    result.getString("updated_at"));
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo cargar la configuración", exception);
        }
    }

    public void update(AppConfig config) {
        String sql = """
                UPDATE app_config SET
                    store_name = ?,
                    store_address = ?,
                    store_phone = ?,
                    ticket_footer = ?,
                    printer_name = ?,
                    paper_width_mm = ?,
                    theme = ?,
                    updated_at = ?
                WHERE id = 1
                """;

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, config.storeName());
            statement.setString(2, config.storeAddress());
            statement.setString(3, config.storePhone());
            statement.setString(4, config.ticketFooter());
            statement.setString(5, config.printerName());
            statement.setInt(6, config.paperWidthMm());
            statement.setString(7, config.theme());
            statement.setString(8,
                    LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo guardar la configuración", exception);
        }
    }
}
