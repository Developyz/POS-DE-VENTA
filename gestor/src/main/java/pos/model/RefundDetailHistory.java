package pos.model;

public record RefundDetailHistory(
        String productName,
        Integer quantity,
        Integer grams,
        long refundAmount, boolean restock) {
    public RefundDetailHistory(String productName,Integer quantity,Integer grams,long refundAmount) {
        this(productName,quantity,grams,refundAmount,false);
    }
}
