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
                SELECT id, category_id, name, sale_unit, unit_price, price_per_kg, active, stock_amount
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
        String sql = "SELECT id, category_id, name, sale_unit, unit_price, price_per_kg, active, stock_amount "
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
        String sql="INSERT INTO product(category_id,name,sale_unit,unit_price,price_per_kg,active) VALUES(?,?,?,?,?,?)";
        try(var connection=DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long id;
                try(var statement=connection.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
                    statement.setLong(1,product.categoryId());statement.setString(2,product.name().trim());
                    statement.setString(3,product.saleUnit().name());statement.setObject(4,product.unitPrice());
                    statement.setObject(5,product.pricePerKg());statement.setInt(6,product.active()?1:0);statement.executeUpdate();
                    try(var keys=statement.getGeneratedKeys()) {if(!keys.next()) throw new SQLException("No se pudo obtener el producto creado");id=keys.getLong(1);}
                }
                if(product.stockAmount()!=null) {
                    if(product.stockAmount()<0) throw new SQLException("El stock inicial no puede ser negativo");
                    StockRepository.write(connection,id,product.saleUnit(),product.stockAmount(),product.stockAmount(),"INITIAL","Stock inicial al crear producto",null,null);
                }
                connection.commit();
                return new Product(id,product.categoryId(),product.name().trim(),product.saleUnit(),product.unitPrice(),product.pricePerKg(),product.active(),product.stockAmount());
            } catch(SQLException|RuntimeException exception) {
                connection.rollback();throw new RepositoryException("No se pudo crear el producto",exception);
            }
        } catch(SQLException exception) {throw new RepositoryException("No se pudo acceder a la base de datos",exception);}
    }

    public static String importKey(Product product) {
        return pos.model.ProductIdentity.key(product);
    }

    public int createAllAtomic(List<Product> products) {
        String sql = "INSERT INTO product(category_id,name,sale_unit,unit_price,price_per_kg,active) VALUES (?,?,?,?,?,1)";
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                var keys = new java.util.HashSet<String>();
                try (var query = connection.createStatement(); var result = query.executeQuery("SELECT * FROM product")) {
                    while (result.next()) { keys.add(importKey(map(result))); }
                }
                var activeCategories = new java.util.HashSet<Long>();
                try (var query = connection.createStatement(); var result = query.executeQuery("SELECT id FROM category WHERE active = 1")) {
                    while (result.next()) { activeCategories.add(result.getLong(1)); }
                }
                try (var statement = connection.prepareStatement(sql)) {
                    for (Product product : products) {
                        if (!activeCategories.contains(product.categoryId())) {
                            throw new RepositoryException("Una categoria ya no esta activa. Vuelve a revisar el archivo.");
                        }
                        if (!keys.add(importKey(product))) {
                            throw new RepositoryException("Producto repetido: " + product.name() + ". No se importo ningun producto.");
                        }
                        statement.setLong(1, product.categoryId());
                        statement.setString(2, product.name().strip());
                        statement.setString(3, product.saleUnit().name());
                        statement.setObject(4, product.unitPrice());
                        statement.setObject(5, product.pricePerKg());
                        statement.executeUpdate();
                    }
                }
                connection.commit();
                return products.size();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                if (exception instanceof RepositoryException repositoryException) { throw repositoryException; }
                throw new RepositoryException("No se importo ningun producto. Revisa el archivo e intenta de nuevo.", exception);
            }
        } catch (SQLException exception) {
            throw new RepositoryException("No se pudo acceder a la base de datos", exception);
        }
    }

    public void update(Product product) {
        String sql = """
                UPDATE product
                SET category_id = ?, name = ?, sale_unit = ?,
                    unit_price = ?, price_per_kg = ?
                WHERE id = ? AND (stock_amount IS NULL OR sale_unit = ?)
                """;

        try (Connection connection = DatabaseManager.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, product.categoryId());
            statement.setString(2, product.name().trim());
            statement.setString(3, product.saleUnit().name());
            statement.setObject(4, product.unitPrice());
            statement.setObject(5, product.pricePerKg());
            statement.setLong(6, product.id());
            statement.setString(7, product.saleUnit().name());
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
                result.getInt("active") == 1, readOptionalAmount(result,"stock_amount") == null ? null : result.getLong("stock_amount"));
    }

    private BigDecimal readOptionalAmount(ResultSet result, String column) throws SQLException {
        long value = result.getLong(column);
        return result.wasNull() ? null : BigDecimal.valueOf(value);
    }
}
