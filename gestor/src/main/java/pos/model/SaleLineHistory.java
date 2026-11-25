package pos.model;

public record SaleLineHistory(
        long id,
        String productName,
        String categoryName,
        SaleUnit saleUnit,
        Integer quantity,
        Integer grams,
        Long appliedUnitPrice,
        Long appliedPricePerKg,
        long lineTotal,
        int returnedQuantity,
        int returnedGrams,
        long refundedAmount) {
}
