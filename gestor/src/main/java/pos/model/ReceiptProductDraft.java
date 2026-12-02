package pos.model;

public record ReceiptProductDraft(boolean selected, String name, long categoryId,
        SaleUnit saleUnit, String salePrice) {}
