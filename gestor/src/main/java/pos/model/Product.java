package pos.model;

import java.math.BigDecimal;

public record Product(
        long id,
        long categoryId,
        String name,
        SaleUnit saleUnit,
        BigDecimal unitPrice,
        BigDecimal pricePerKg,
        boolean active,
        Long stockAmount) {
    public Product(long id, long categoryId, String name, SaleUnit saleUnit,
            BigDecimal unitPrice, BigDecimal pricePerKg, boolean active) {
        this(id, categoryId, name, saleUnit, unitPrice, pricePerKg, active, null);
    }
}
