package pos.model;

public record RefundDetail(
        long saleDetailId,
        Integer quantity,
        Integer grams,
        boolean restock) {
    public RefundDetail(long saleDetailId, Integer quantity, Integer grams) {
        this(saleDetailId, quantity, grams, false);
    }
}
