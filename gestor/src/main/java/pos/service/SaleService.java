package pos.service;

import java.util.List;
import java.util.HashSet;
import java.util.Set;

import pos.model.PaymentMethod;
import pos.model.SaleDetail;
import pos.model.SalePayment;
import pos.repository.SaleRepository;

public class SaleService {
    private final SaleRepository repository;

    public SaleService(SaleRepository repository) {
        this.repository = repository;
    }

    public long createSale(
            List<SaleDetail> details,
            List<SalePayment> payments) {
        return createSaleWithReceipt(details, payments).id();
    }

    public pos.model.SavedSale createSaleWithReceipt(List<SaleDetail> details, List<SalePayment> payments) {
        validateSale(details,payments);
        return repository.createSaleWithReceipt(details,payments);
    }

    /** Validates a checkout review without registering money or inventory movements. */
    public void validateSale(List<SaleDetail> details, List<SalePayment> payments) {
        if (details == null || details.isEmpty()) {
            throw new ValidationException("La venta requiere al menos un producto");
        }
        if (payments == null || payments.isEmpty()) {
            throw new ValidationException("La venta requiere al menos un medio de pago");
        }
        if (payments.size() > 2) {
            throw new ValidationException("Una venta admite como máximo dos medios de pago");
        }

        for (SaleDetail detail : details) {
            if (detail.productId() <= 0) {
                throw new ValidationException("Producto inválido");
            }
            if ((detail.quantity() == null) == (detail.grams() == null)) {
                throw new ValidationException(
                        "Cada línea debe indicar cantidad o peso, pero no ambos");
            }
            if (detail.quantity() != null && detail.quantity() <= 0) {
                throw new ValidationException("La cantidad debe ser mayor que cero");
            }
            if (detail.grams() != null && detail.grams() <= 0) {
                throw new ValidationException("El peso debe ser mayor que cero");
            }
        }

        long appliedTotal = 0;
        Set<PaymentMethod> methods = new HashSet<>();
        for (SalePayment payment : payments) {
            if (payment.method() == null) {
                throw new ValidationException("Debe indicar el medio de pago");
            }
            if (!methods.add(payment.method())) {
                throw new ValidationException("No se puede repetir el medio de pago");
            }
            if (payment.appliedAmount() <= 0) {
                throw new ValidationException("Cada medio debe cubrir un importe mayor que cero");
            }
            try {
                appliedTotal = Math.addExact(appliedTotal, payment.appliedAmount());
            } catch (ArithmeticException exception) {
                throw new ValidationException("El total de pagos excede el límite permitido");
            }
            if (payment.method() == PaymentMethod.CASH
                    && (payment.tenderedAmount() == null
                    || payment.tenderedAmount() < payment.appliedAmount())) {
                throw new ValidationException(
                        "El efectivo entregado debe cubrir el importe aplicado");
            }
            if (payment.method() != PaymentMethod.CASH
                    && payment.tenderedAmount() != null) {
                throw new ValidationException(
                        "Solo efectivo admite efectivo entregado");
            }
        }

        if (appliedTotal <= 0) {
            throw new ValidationException("El total aplicado debe ser mayor que cero");
        }


    }

    public String findTicketNumber(long saleId) {
        if (saleId <= 0) {
            throw new ValidationException("Venta inválida");
        }
        return repository.findTicketNumber(saleId);
    }
}
