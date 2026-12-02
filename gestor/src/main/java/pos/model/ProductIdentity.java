package pos.model;

import java.util.Locale;

public final class ProductIdentity {
    private ProductIdentity() { }
    public static String key(String name, long categoryId, SaleUnit unit) {
        return categoryId + "|" + unit + "|" + name.strip().toLowerCase(Locale.ROOT);
    }
    public static String key(Product product) { return key(product.name(), product.categoryId(), product.saleUnit()); }
}
