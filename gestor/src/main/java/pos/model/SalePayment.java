package pos.model;

public record SalePayment(
        PaymentMethod method,
        long appliedAmount,
        Long tenderedAmount) {
}
