package pos.model;

import java.util.List;

public record SaleHistory(
        SaleSummary summary,
        List<SaleLineHistory> lines,
        List<SalePaymentHistory> payments,
        List<RefundHistory> refunds) {

    public SaleHistory {
        lines = List.copyOf(lines);
        payments = List.copyOf(payments);
        refunds = List.copyOf(refunds);
    }
}
