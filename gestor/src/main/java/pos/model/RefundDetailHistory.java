package pos.model;

public record RefundDetailHistory(
        String productName,
        Integer quantity,
        Integer grams,
        long refundAmount) {
}
