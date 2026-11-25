package pos.model;

import java.util.List;

public record Refund(
        long saleId,
        String reason,
        PaymentMethod paymentMethod,
        String transferReference,
        List<RefundDetail> details) {
}
