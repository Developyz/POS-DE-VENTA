package pos.service;

import java.time.LocalDate;
import java.util.List;

import pos.model.SaleHistory;
import pos.model.SaleSummary;
import pos.repository.SaleHistoryRepository;

public class SaleHistoryService {
    private final SaleHistoryRepository repository;

    public SaleHistoryService(SaleHistoryRepository repository) {
        this.repository = repository;
    }

    public List<SaleSummary> findSales(
            LocalDate fromDate,
            LocalDate toDate,
            String ticketNumber) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ValidationException(
                    "La fecha inicial no puede ser posterior a la fecha final");
        }
        return repository.findSales(fromDate, toDate, ticketNumber);
    }

    public SaleHistory findSaleHistory(long saleId) {
        if (saleId <= 0) {
            throw new ValidationException("Venta inválida");
        }
        return repository.findSaleHistory(saleId);
    }
}
