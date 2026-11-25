package pos.model;

import java.time.LocalDateTime;
import java.util.List;

public record RefundHistory(
        long id,
        LocalDateTime refundedAt,
        String reason,
        long totalAmount,
        PaymentMethod paymentMethod,
        String transferReference,
        List<RefundDetailHistory> details) {

    public RefundHistory {
        details = List.copyOf(details);
    }
}
