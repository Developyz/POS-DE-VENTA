package pos.model;

import java.math.BigDecimal;

public record Product(
        long id,
        long categoryId,
        String name,
        SaleUnit saleUnit,
        BigDecimal unitPrice,
        BigDecimal pricePerKg,
        boolean active) {
}
