package pos.repository;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import pos.database.DatabaseManager;
import pos.model.*;

/** Stock writes and their audit movement always share the caller's transaction. */
public class StockRepository {
    public record State(String name, SaleUnit unit, Long amount) { }

    public static State read(Connection connection, long productId) throws SQLException {
        try (var statement=connection.prepareStatement("SELECT name,sale_unit,stock_amount FROM product WHERE id=?")) {
            statement.setLong(1,productId);
            try(var row=statement.executeQuery()) {
                if(!row.next()) throw new SQLException("El producto ya no existe");
                long amount=row.getLong("stock_amount"); Long optional=row.wasNull()?null:amount;
                return new State(row.getString("name"),SaleUnit.valueOf(row.getString("sale_unit")),optional);
            }
        }
    }

    public static void write(Connection connection,long productId,SaleUnit unit,long delta,long balance,
            String type,String reason,Long saleId,Long refundId) throws SQLException {
        try(var statement=connection.prepareStatement("UPDATE product SET stock_amount=? WHERE id=? AND sale_unit=?")) {
            statement.setLong(1,balance); statement.setLong(2,productId); statement.setString(3,unit.name());
            if(statement.executeUpdate()!=1) throw new SQLException("Cambió el producto. Vuelve a revisar el stock.");
        }
        try(var statement=connection.prepareStatement("INSERT INTO stock_movement(product_id,occurred_at,sale_unit,movement_type,delta,balance,reason,sale_id,refund_id) VALUES(?,?,?,?,?,?,?,?,?)")) {
            statement.setLong(1,productId); statement.setString(2,LocalDateTime.now().toString()); statement.setString(3,unit.name());
            statement.setString(4,type); statement.setLong(5,delta); statement.setLong(6,balance); statement.setString(7,reason);
            statement.setObject(8,saleId);statement.setObject(9,refundId);statement.executeUpdate();
        }
    }

    public void adjust(long productId,SaleUnit expectedUnit,StockOperation operation,long amount,String reason,Long expectedBalance,boolean checkBalance) {
        try(var connection=DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                var state=read(connection,productId);
                if(state.unit()!=expectedUnit) throw new RepositoryException("Cambió la modalidad. Vuelve a abrir el stock del producto.");
                if(operation==StockOperation.INITIAL && state.amount()!=null) throw new RepositoryException("El stock inicial ya está registrado. Usa un conteo físico para corregirlo.");
                if(operation!=StockOperation.INITIAL && state.amount()==null) throw new RepositoryException("Primero registra el conteo inicial.");
                if(checkBalance && operation==StockOperation.COUNT && !Objects.equals(state.amount(),expectedBalance))
                    throw new RepositoryException("El stock cambió mientras hacías el conteo. Vuelve al catálogo, revisa el saldo y abre otra vez esta pantalla.");
                long previous=state.amount()==null?0:state.amount();
                long balance=switch(operation) {
                    case INITIAL,COUNT -> amount;
                    case ENTRY,RETURN -> Math.addExact(previous,amount);
                    case LOSS -> Math.subtractExact(previous,amount);
                };
                write(connection,productId,state.unit(),Math.subtractExact(balance,previous),balance,operation.name(),reason,null,null);
                connection.commit();
            } catch(SQLException|RuntimeException exception) {
                connection.rollback();
                if(exception instanceof RepositoryException repository) throw repository;
                throw new RepositoryException("No se pudo guardar el movimiento de stock",exception);
            }
        } catch(SQLException exception) {throw new RepositoryException("No se pudo acceder al stock",exception);}
    }

    public List<StockMovement> history(long productId) {
        var movements=new ArrayList<StockMovement>();
        try(var connection=DatabaseManager.getConnection();var statement=connection.prepareStatement(
                "SELECT * FROM stock_movement WHERE product_id=? ORDER BY id DESC LIMIT 100")) {
            statement.setLong(1,productId);
            try(var row=statement.executeQuery()) {
                while(row.next()) movements.add(new StockMovement(row.getString("occurred_at"),row.getString("movement_type"),
                        row.getLong("delta"),row.getLong("balance"),row.getString("reason"),SaleUnit.valueOf(row.getString("sale_unit"))));
            }
            return movements;
        } catch(SQLException exception) {throw new RepositoryException("No se pudieron cargar los movimientos",exception);}
    }
}
