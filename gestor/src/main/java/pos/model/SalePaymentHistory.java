package pos.model;

public record SalePaymentHistory(
        PaymentMethod method,
        long appliedAmount,
        Long tenderedAmount,
        Long changeAmount) {
}
