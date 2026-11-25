package pos.repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import pos.database.DatabaseManager;
import pos.model.Product;
import pos.model.SaleUnit;

public class ProductRepository {

    public Product findById(long id) {
        String sql = """
                SELECT id, category_id, name, sale_unit, unit_price, price_per_kg, active
                FROM product
                WHERE id = ?
                """;

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? map(result) : null;
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo cargar el producto", exception);
        }
    }

    public List<Product> findActiveByName(String search) {
        return findByName(search, true);
    }

    public List<Product> findByName(String search, boolean activeOnly) {
        String sql = "SELECT id, category_id, name, sale_unit, unit_price, price_per_kg, active "
                + "FROM product WHERE LOWER(name) LIKE LOWER(?)"
                + (activeOnly ? " AND active = 1" : "")
                + " ORDER BY name";
        List<Product> products = new ArrayList<>();

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "%" + search.trim() + "%");
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    products.add(map(result));
                }
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudieron buscar los productos", exception);
        }

        return products;
    }

    public Product create(Product product) {
        String sql = """
                INSERT INTO product(
                    category_id, name, sale_unit, unit_price, price_per_kg, active
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, product.categoryId());
            statement.setString(2, product.name().trim());
            statement.setString(3, product.saleUnit().name());
            statement.setObject(4, product.unitPrice());
            statement.setObject(5, product.pricePerKg());
            statement.setInt(6, product.active() ? 1 : 0);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return new Product(
                            keys.getLong(1),
                            product.categoryId(),
                            product.name().trim(),
                            product.saleUnit(),
                            product.unitPrice(),
                            product.pricePerKg(),
                            product.active());
                }
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo crear el producto", exception);
        }

        throw new RepositoryException("No se pudo obtener el producto creado");
    }

    public void update(Product product) {
        String sql = """
                UPDATE product
                SET category_id = ?, name = ?, sale_unit = ?,
                    unit_price = ?, price_per_kg = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, product.categoryId());
            statement.setString(2, product.name().trim());
            statement.setString(3, product.saleUnit().name());
            statement.setObject(4, product.unitPrice());
            statement.setObject(5, product.pricePerKg());
            statement.setLong(6, product.id());
            if (statement.executeUpdate() == 0) {
                throw new RepositoryException("El producto ya no existe");
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo actualizar el producto", exception);
        }
    }

    public void setActive(long id, boolean active) {
        String sql = "UPDATE product SET active = ? WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, active ? 1 : 0);
            statement.setLong(2, id);
            if (statement.executeUpdate() == 0) {
                throw new RepositoryException("El producto ya no existe");
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo cambiar el estado del producto", exception);
        }
    }

    private Product map(ResultSet result) throws SQLException {
        return new Product(
                result.getLong("id"),
                result.getLong("category_id"),
                result.getString("name"),
                SaleUnit.valueOf(result.getString("sale_unit")),
                readOptionalAmount(result, "unit_price"),
                readOptionalAmount(result, "price_per_kg"),
                result.getInt("active") == 1);
    }

    private BigDecimal readOptionalAmount(ResultSet result, String column) throws SQLException {
        long value = result.getLong(column);
        return result.wasNull() ? null : BigDecimal.valueOf(value);
    }
}
