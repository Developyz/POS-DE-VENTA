package pos.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import pos.model.PaymentMethod;
import pos.model.Refund;
import pos.model.RefundDetail;
import pos.repository.RefundRepository;

public class RefundService {
    private final RefundRepository repository;

    public RefundService(RefundRepository repository) {
        this.repository = repository;
    }

    public long createRefund(Refund refund) {
        if (refund == null) {
            throw new ValidationException("La devolución es obligatoria");
        }
        if (refund.saleId() <= 0) {
            throw new ValidationException("Venta inválida");
        }
        if (refund.reason() == null || refund.reason().trim().isEmpty()) {
            throw new ValidationException("El motivo de devolución es obligatorio");
        }
        if (refund.details() == null || refund.details().isEmpty()) {
            throw new ValidationException(
                    "La devolución requiere al menos una línea");
        }
        validateRefundDetails(refund.details());
        if (refund.paymentMethod() != PaymentMethod.CASH
                && refund.paymentMethod() != PaymentMethod.TRANSFER) {
            throw new ValidationException(
                    "El reembolso debe ser en efectivo o transferencia");
        }
        if (refund.paymentMethod() == PaymentMethod.TRANSFER
                && refund.transferReference() != null
                && refund.transferReference().trim().isEmpty()) {
            throw new ValidationException("La referencia de transferencia no es válida");
        }
        if (refund.paymentMethod() == PaymentMethod.CASH
                && refund.transferReference() != null) {
            throw new ValidationException(
                    "La referencia solo corresponde a reembolsos por transferencia");
        }

        return repository.createRefund(refund);
    }

    public long estimateRefundTotal(long saleId, List<RefundDetail> details) {
        if (saleId <= 0) {
            throw new ValidationException("Venta inválida");
        }
        if (details == null || details.isEmpty()) {
            throw new ValidationException(
                    "La devolución requiere al menos una línea");
        }
        validateRefundDetails(details);
        return repository.estimateRefundTotal(saleId, details);
    }

    private void validateRefundDetails(List<RefundDetail> details) {
        Set<Long> saleDetailIds = new HashSet<>();
        for (RefundDetail detail : details) {
            if (detail == null) {
                throw new ValidationException("Detalle de devolución inválido");
            }
            if (detail.saleDetailId() <= 0) {
                throw new ValidationException("Detalle de venta inválido");
            }
            if (!saleDetailIds.add(detail.saleDetailId())) {
                throw new ValidationException(
                        "No se puede repetir un producto en la devolución");
            }
            if ((detail.quantity() == null) == (detail.grams() == null)) {
                throw new ValidationException(
                        "Cada devolución debe usar cantidad o peso, pero no ambos");
            }
            if (detail.quantity() != null && detail.quantity() <= 0) {
                throw new ValidationException(
                        "La cantidad devuelta debe ser mayor que cero");
            }
            if (detail.grams() != null && detail.grams() <= 0) {
                throw new ValidationException(
                        "El peso devuelto debe ser mayor que cero");
            }
        }
    }
}
