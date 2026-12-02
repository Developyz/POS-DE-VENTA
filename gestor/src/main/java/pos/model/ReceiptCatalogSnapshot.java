package pos.model;

import java.util.List;

public record ReceiptCatalogSnapshot(List<Product> products, List<Category> categories) {
    public ReceiptCatalogSnapshot { products = List.copyOf(products); categories = List.copyOf(categories); }
}
