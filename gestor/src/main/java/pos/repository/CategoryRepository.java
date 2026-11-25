package pos.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import pos.database.DatabaseManager;
import pos.model.Category;

public class CategoryRepository {

    public boolean isActive(long id) {
        String sql = "SELECT 1 FROM category WHERE id = ? AND active = 1";

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo validar la categoría", exception);
        }
    }

    public List<Category> findAllActive() {
        return findByStatus(true);
    }

    public List<Category> findAll() {
        return findByStatus(null);
    }

    public boolean nameExists(String name, long excludingId) {
        String sql = "SELECT 1 FROM category WHERE name = ? COLLATE NOCASE AND id <> ? LIMIT 1";

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name.trim());
            statement.setLong(2, excludingId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo validar el nombre de la categoría", exception);
        }
    }

    public Category create(Category category) {
        String sql = """
                INSERT INTO category(name, active, icon_key, color_hex)
                VALUES (?, 1, ?, ?)
                """;

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, category.name().trim());
            statement.setString(2, category.iconKey());
            statement.setString(3, category.colorHex());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return new Category(
                            keys.getLong(1),
                            category.name().trim(),
                            true,
                            category.iconKey(),
                            category.colorHex());
                }
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo crear la categoría", exception);
        }

        throw new RepositoryException("No se pudo obtener la categoría creada");
    }

    public void update(Category category) {
        String sql = """
                UPDATE category
                SET name = ?, icon_key = ?, color_hex = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, category.name().trim());
            statement.setString(2, category.iconKey());
            statement.setString(3, category.colorHex());
            statement.setLong(4, category.id());
            if (statement.executeUpdate() == 0) {
                throw new RepositoryException("La categoría ya no existe");
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo actualizar la categoría", exception);
        }
    }

    public void setActive(long id, boolean active) {
        String sql = "UPDATE category SET active = ? WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, active ? 1 : 0);
            statement.setLong(2, id);
            if (statement.executeUpdate() == 0) {
                throw new RepositoryException("La categoría ya no existe");
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo cambiar el estado de la categoría", exception);
        }
    }

    public void delete(long id) {
        String sql = "DELETE FROM category WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            if (statement.executeUpdate() == 0) {
                throw new RepositoryException("La categoría ya no existe");
            }
        } catch (SQLException exception) {
            throw new RepositoryException(
                    "No se puede eliminar la categoría porque está asociada a productos",
                    exception);
        }
    }

    private List<Category> findByStatus(Boolean active) {
        String sql = """
                SELECT id, name, active, icon_key, color_hex
                FROM category
                """ + (active == null ? "" : " WHERE active = 1") + " ORDER BY name COLLATE NOCASE";
        List<Category> categories = new ArrayList<>();

        try (Connection connection = DatabaseManager.getConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                categories.add(map(result));
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudieron cargar las categorías", exception);
        }

        return categories;
    }

    private Category map(ResultSet result) throws SQLException {
        return new Category(
                result.getLong("id"),
                result.getString("name"),
                result.getInt("active") == 1,
                result.getString("icon_key"),
                result.getString("color_hex"));
    }
}
