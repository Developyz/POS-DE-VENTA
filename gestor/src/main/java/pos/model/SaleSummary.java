package pos.model;

import java.time.LocalDateTime;

public record SaleSummary(
        long id,
        String ticketNumber,
        LocalDateTime soldAt,
        long totalAmount,
        long refundedAmount,
        long netAmount) {
}
