package pos.model;

public record SaleDetail(
        long productId,
        Integer quantity,
        Integer grams) {

    public SaleDetail {
        if ((quantity == null) == (grams == null)) {
            throw new IllegalArgumentException(
                    "Una línea debe usar cantidad o gramos, pero no ambos");
        }
    }
}
