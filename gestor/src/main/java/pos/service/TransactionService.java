package pos.service;

import java.util.List;

import pos.model.Refund;
import pos.model.SaleDetail;
import pos.model.SalePayment;

public class TransactionService {
    private final SaleService saleService;
    private final RefundService refundService;

    public TransactionService(
            SaleService saleService,
            RefundService refundService) {
        this.saleService = saleService;
        this.refundService = refundService;
    }

    public long createSale(
            List<SaleDetail> details,
            List<SalePayment> payments) {
        return saleService.createSale(details, payments);
    }

    public long createRefund(Refund refund) {
        return refundService.createRefund(refund);
    }
}
