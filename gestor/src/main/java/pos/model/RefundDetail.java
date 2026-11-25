package pos.model;

public record RefundDetail(
        long saleDetailId,
        Integer quantity,
        Integer grams) {
}
