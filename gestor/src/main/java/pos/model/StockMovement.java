package pos.model;

public record StockMovement(String occurredAt, String type, long delta, long balance, String reason, SaleUnit unit) { }
